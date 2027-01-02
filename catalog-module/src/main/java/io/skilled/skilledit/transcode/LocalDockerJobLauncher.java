package io.skilled.skilledit.transcode;

import io.skilled.skilledit.properties.GcpStorageProperties;
import io.skilled.skilledit.properties.TranscoderProperties;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

/**
 * Runs skilledit-worker as a detached container on the local Docker daemon, then watches it until it exits.
 * The worker publishes no event when it fails with a system error (exit code != 0), so the watcher marks the
 * lesson FAILED with the exit code and the last log lines; otherwise the lesson would stay PROCESSING forever.
 * On exit 0 the watcher also applies the event the worker logged as published, in case the Pub/Sub delivery
 * is lost or dropped; applying it twice is harmless because READY is terminal.
 */
@Slf4j
@Component
@ConditionalOnProperty(name = "transcoder.launcher", havingValue = "local-docker", matchIfMissing = true)
public class LocalDockerJobLauncher implements TranscodeJobLauncher {

    static final String CONTAINER_KEY_PATH = "/tmp/gcp-key.json";
    static final String CONTAINER_LABEL = "skilledit.transcode=true";
    static final int LOG_TAIL_LINES = 40;
    private static final long CLEANUP_TIMEOUT_SECONDS = 30;
    /** Prefix of the line the worker's PubSubEventPublisher logs once an event is published, followed by "): {json}". */
    static final String PUBLISHED_EVENT_MARKER = "Published TranscodeEvent (";
    static final String NO_EVENT_MESSAGE = "Transcode worker exited normally but published no status event";

    private final TranscoderProperties transcoderProperties;
    private final GcpStorageProperties gcpStorageProperties;
    private final LessonTranscodeStatusService statusService;
    private final JsonMapper jsonMapper;

    public LocalDockerJobLauncher(TranscoderProperties transcoderProperties,
                                  GcpStorageProperties gcpStorageProperties,
                                  LessonTranscodeStatusService statusService,
                                  JsonMapper jsonMapper) {
        this.transcoderProperties = transcoderProperties;
        this.gcpStorageProperties = gcpStorageProperties;
        this.statusService = statusService;
        this.jsonMapper = jsonMapper;
    }

    /** Result of one docker CLI call; exitCode is null if the call did not finish within its timeout. */
    record DockerResult(Integer exitCode, String output) {
        boolean succeeded() {
            return exitCode != null && exitCode == 0;
        }
    }

    @Override
    public void launch(UUID courseId, UUID sectionId, UUID lessonId, String rawGcsUri) {
        TranscoderProperties.LocalConfig local = transcoderProperties.getLocal();
        if (!Files.isRegularFile(Path.of(local.getGcpKeyPath()))) {
            throw new TranscodeLaunchException("GCP key file not found at " + local.getGcpKeyPath());
        }

        String containerName = "transcode-" + lessonId + "-" + System.currentTimeMillis();
        List<String> command = buildCommand(containerName, courseId, sectionId, lessonId, rawGcsUri);

        DockerResult result = runDocker(command, local.getLaunchTimeoutSeconds());
        if (result.exitCode() == null) {
            throw new TranscodeLaunchException(
                    "docker run did not return within " + local.getLaunchTimeoutSeconds() + "s");
        }
        if (!result.succeeded()) {
            throw new TranscodeLaunchException(
                    "docker run exited with code " + result.exitCode() + ": " + result.output());
        }
        log.info("Started transcode container {} (id {}) for lesson {} from {}",
                containerName, lastLine(result.output()), lessonId, rawGcsUri);

        startWatcher(() -> watchContainer(containerName, lessonId));
    }

    List<String> buildCommand(String containerName, UUID courseId, UUID sectionId, UUID lessonId, String rawGcsUri) {
        TranscoderProperties.LocalConfig local = transcoderProperties.getLocal();
        // No --rm: the watcher reads the logs of a failed container before removing it.
        return List.of(
                local.getDockerBinary(), "run", "-d",
                "--name", containerName,
                "--label", CONTAINER_LABEL,
                "-v", local.getGcpKeyPath() + ":" + CONTAINER_KEY_PATH + ":ro",
                "-e", "GOOGLE_APPLICATION_CREDENTIALS=" + CONTAINER_KEY_PATH,
                "-e", "UPLOAD_CONCURRENCY=" + local.getUploadConcurrency(),
                "-e", "COURSE_ID=" + courseId,
                "-e", "SECTION_ID=" + sectionId,
                "-e", "LESSON_ID=" + lessonId,
                "-e", "RAW_GCS_URI=" + rawGcsUri,
                "-e", "HLS_BUCKET_NAME=" + gcpStorageProperties.getStorage().getHlsBucketName(),
                local.getImage());
    }

    /** Overridden in tests to run the watcher synchronously. */
    void startWatcher(Runnable watcher) {
        Thread.ofVirtual().name("transcode-watch").start(watcher);
    }

    /**
     * Blocks until the container exits, then removes it. Non-zero exit: marks the lesson FAILED.
     * Zero exit: applies the event the worker logged as published, or marks FAILED if it logged none.
     */
    void watchContainer(String containerName, UUID lessonId) {
        try {
            // No timeout: the worker enforces its own ffmpeg/upload timeouts. This runs on a virtual thread.
            DockerResult wait = runDocker(List.of(docker(), "wait", containerName), 0);
            Integer exitCode = wait.succeeded() ? parseExitCode(wait.output()) : null;
            if (exitCode == null) {
                log.error("Could not get the exit code of transcode container {} for lesson {}: {}",
                        containerName, lessonId, wait.output());
                return;
            }
            if (exitCode == 0) {
                log.info("Transcode container {} for lesson {} exited normally", containerName, lessonId);
                applyPublishedEvent(containerName, lessonId);
                return;
            }

            DockerResult logs = runDocker(
                    List.of(docker(), "logs", "--tail", String.valueOf(LOG_TAIL_LINES), containerName),
                    CLEANUP_TIMEOUT_SECONDS);
            log.error("Transcode container {} for lesson {} exited with code {}. Last {} log lines:\n{}",
                    containerName, lessonId, exitCode, LOG_TAIL_LINES, logs.output());
            statusService.markFailed(lessonId,
                    "Transcode worker exited with code " + exitCode + ": " + lastErrorLines(logs.output()));
        } catch (RuntimeException ex) {
            log.error("Watching transcode container {} for lesson {} failed", containerName, lessonId, ex);
        } finally {
            removeContainer(containerName);
        }
    }

    /** Safety net for a lost or dropped Pub/Sub event: re-applies what the worker says it published. */
    private void applyPublishedEvent(String containerName, UUID lessonId) {
        // Full log: the publish line comes just before shutdown, but a short job's log is small anyway
        DockerResult logs = runDocker(List.of(docker(), "logs", containerName), CLEANUP_TIMEOUT_SECONDS);
        if (!logs.succeeded()) {
            log.warn("Could not read logs of transcode container {} for lesson {}: {}",
                    containerName, lessonId, logs.output());
            return;
        }
        Optional<TranscodeEventPayload> event = findPublishedEvent(logs.output());
        if (event.isEmpty()) {
            log.error("Transcode container {} for lesson {} exited normally but logged no published event",
                    containerName, lessonId);
            statusService.markFailed(lessonId, NO_EVENT_MESSAGE);
            return;
        }
        if (!lessonId.equals(event.get().lessonId())) {
            log.error("Transcode container {} published an event for lesson {}, expected {}; not applying it",
                    containerName, event.get().lessonId(), lessonId);
            return;
        }
        LessonTranscodeStatusService.Outcome outcome = statusService.applyTranscodeResult(event.get());
        log.info("Applied {} event from transcode container {} logs for lesson {}: {}",
                event.get().status(), containerName, lessonId, outcome);
    }

    /** The last READY or FAILED event the worker logged as published, if any. */
    Optional<TranscodeEventPayload> findPublishedEvent(String logs) {
        if (logs == null) {
            return Optional.empty();
        }
        List<String> lines = logs.lines().filter(l -> l.contains(PUBLISHED_EVENT_MARKER)).toList();
        for (int i = lines.size() - 1; i >= 0; i--) {
            String line = lines.get(i);
            int json = line.indexOf("): {", line.indexOf(PUBLISHED_EVENT_MARKER));
            if (json < 0) {
                continue;
            }
            try {
                TranscodeEventPayload event = jsonMapper.readValue(line.substring(json + 3).trim(), TranscodeEventPayload.class);
                if (event != null && event.lessonId() != null && (event.isReady() || event.isFailed())) {
                    return Optional.of(event);
                }
            } catch (JacksonException ex) {
                log.warn("Unreadable published-event line in transcode logs: {}", ex.getOriginalMessage());
            }
        }
        return Optional.empty();
    }

    private void removeContainer(String containerName) {
        try {
            DockerResult rm = runDocker(List.of(docker(), "rm", "-f", containerName), CLEANUP_TIMEOUT_SECONDS);
            if (!rm.succeeded()) {
                log.warn("Could not remove transcode container {}: {}", containerName, rm.output());
            }
        } catch (RuntimeException ex) {
            log.warn("Could not remove transcode container {}", containerName, ex);
        }
    }

    /**
     * Runs a docker CLI command (argument list, no shell, so values cannot inject commands).
     * timeoutSeconds <= 0 waits without a limit.
     */
    DockerResult runDocker(List<String> command, long timeoutSeconds) {
        Process process;
        try {
            process = new ProcessBuilder(command).redirectErrorStream(true).start();
        } catch (IOException ex) {
            throw new TranscodeLaunchException("Could not run '" + command.getFirst() + "': " + ex.getMessage(), ex);
        }

        // Drain output while waiting so a chatty CLI (e.g. image pull progress) cannot fill the pipe and block.
        CompletableFuture<String> output = CompletableFuture.supplyAsync(() -> readOutput(process));
        try {
            if (timeoutSeconds > 0) {
                if (!process.waitFor(timeoutSeconds, TimeUnit.SECONDS)) {
                    process.destroyForcibly();
                    return new DockerResult(null, "timed out after " + timeoutSeconds + "s");
                }
            } else {
                process.waitFor();
            }
            return new DockerResult(process.exitValue(), output.join());
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            process.destroyForcibly();
            throw new TranscodeLaunchException("Interrupted while running " + String.join(" ", command.subList(0, 2)), ex);
        }
    }

    private String docker() {
        return transcoderProperties.getLocal().getDockerBinary();
    }

    static Integer parseExitCode(String output) {
        try {
            return Integer.parseInt(lastLine(output));
        } catch (NumberFormatException ex) {
            return null;
        }
    }

    /**
     * The useful part of a Spring Boot failure is the ERROR line and the root "Caused by" lines, not the stack frames.
     * Falls back to the last few lines when there are none.
     */
    static String lastErrorLines(String logs) {
        if (logs == null || logs.isBlank()) {
            return "<no logs>";
        }
        List<String> lines = logs.lines().map(String::strip).filter(l -> !l.isEmpty()).toList();
        List<String> picked = new ArrayList<>();
        for (String line : lines) {
            if (line.contains(" ERROR ") || line.startsWith("Caused by:")) {
                picked.add(line);
            }
        }
        if (picked.isEmpty()) {
            picked = lines.subList(Math.max(0, lines.size() - 5), lines.size());
        }
        return String.join(" | ", picked);
    }

    private static String readOutput(Process process) {
        try (InputStream in = process.getInputStream()) {
            return new String(in.readAllBytes(), StandardCharsets.UTF_8).trim();
        } catch (IOException ex) {
            return "<output unavailable: " + ex.getMessage() + ">";
        }
    }

    private static String lastLine(String output) {
        int idx = output.lastIndexOf('\n');
        return idx < 0 ? output.trim() : output.substring(idx + 1).trim();
    }
}
