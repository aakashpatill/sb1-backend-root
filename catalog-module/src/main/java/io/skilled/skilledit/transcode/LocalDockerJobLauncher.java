package io.skilled.skilledit.transcode;

import io.skilled.skilledit.properties.GcpStorageProperties;
import io.skilled.skilledit.properties.TranscoderProperties;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

/** Runs skilledit-worker as a detached container on the local Docker daemon. */
@Slf4j
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(name = "transcoder.launcher", havingValue = "local-docker", matchIfMissing = true)
public class LocalDockerJobLauncher implements TranscodeJobLauncher {

    static final String CONTAINER_KEY_PATH = "/tmp/gcp-key.json";

    private final TranscoderProperties transcoderProperties;
    private final GcpStorageProperties gcpStorageProperties;

    @Override
    public void launch(UUID courseId, UUID sectionId, UUID lessonId, String rawGcsUri) {
        TranscoderProperties.LocalConfig local = transcoderProperties.getLocal();
        if (!Files.isRegularFile(Path.of(local.getGcpKeyPath()))) {
            throw new TranscodeLaunchException("GCP key file not found at " + local.getGcpKeyPath());
        }

        String containerName = "transcode-" + lessonId + "-" + System.currentTimeMillis();
        List<String> command = buildCommand(containerName, courseId, sectionId, lessonId, rawGcsUri);

        // Arguments are passed as a list (no shell), so values cannot inject extra commands.
        Process process;
        try {
            process = new ProcessBuilder(command).redirectErrorStream(true).start();
        } catch (IOException ex) {
            throw new TranscodeLaunchException(
                    "Could not run '" + local.getDockerBinary() + "': " + ex.getMessage(), ex);
        }

        // Drain output while waiting so a chatty CLI (e.g. image pull progress) cannot fill the pipe and block.
        CompletableFuture<String> output = CompletableFuture.supplyAsync(() -> readOutput(process));
        try {
            if (!process.waitFor(local.getLaunchTimeoutSeconds(), TimeUnit.SECONDS)) {
                process.destroyForcibly();
                throw new TranscodeLaunchException(
                        "docker run did not return within " + local.getLaunchTimeoutSeconds() + "s");
            }
            String cliOutput = output.join();
            if (process.exitValue() != 0) {
                throw new TranscodeLaunchException(
                        "docker run exited with code " + process.exitValue() + ": " + cliOutput);
            }
            log.info("Started transcode container {} (id {}) for lesson {} from {}",
                    containerName, lastLine(cliOutput), lessonId, rawGcsUri);
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            process.destroyForcibly();
            throw new TranscodeLaunchException("Interrupted while starting transcode container", ex);
        }
    }

    List<String> buildCommand(String containerName, UUID courseId, UUID sectionId, UUID lessonId, String rawGcsUri) {
        TranscoderProperties.LocalConfig local = transcoderProperties.getLocal();
        return List.of(
                local.getDockerBinary(), "run", "--rm", "-d",
                "--name", containerName,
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

    private static String readOutput(Process process) {
        try (InputStream in = process.getInputStream()) {
            return new String(in.readAllBytes(), StandardCharsets.UTF_8).trim();
        } catch (IOException ex) {
            return "<output unavailable: " + ex.getMessage() + ">";
        }
    }

    private static String lastLine(String output) {
        int idx = output.lastIndexOf('\n');
        return idx < 0 ? output : output.substring(idx + 1).trim();
    }
}
