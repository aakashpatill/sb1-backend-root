package io.skilled.skilledit.transcode;

import io.skilled.skilledit.properties.GcpStorageProperties;
import io.skilled.skilledit.properties.TranscoderProperties;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.mockito.ArgumentCaptor;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

class LocalDockerJobLauncherTest {

    private static final UUID COURSE_ID = UUID.fromString("11111111-1111-1111-1111-111111111111");
    private static final UUID SECTION_ID = UUID.fromString("22222222-2222-2222-2222-222222222222");
    private static final UUID LESSON_ID = UUID.fromString("33333333-3333-3333-3333-333333333333");

    private static final JsonMapper JSON = JsonMapper.builder().build();
    private static final String PUBLISHED_READY_LOGS = """
            2027-01-02T09:35:28Z  INFO 1 --- [main] c.skilledit.worker.TranscodeJobRunner : Job succeeded in 42s
            2027-01-02T09:35:29Z  INFO 1 --- [main] c.skilledit.worker.PubSubEventPublisher : Published TranscodeEvent \
            (status=READY, messageId=123): {"courseId":"11111111-1111-1111-1111-111111111111",\
            "lessonId":"33333333-3333-3333-3333-333333333333","status":"READY","hlsManifestUrl":"c/s/l/master.m3u8",\
            "durationSeconds":6,"errorMessage":null}
            2027-01-02T09:35:29Z  INFO 1 --- [main] com.skilledit.worker.WorkspaceManager : Cleaned up workspace /tmp/x
            """;

    private final LessonTranscodeStatusService statusService = mock(LessonTranscodeStatusService.class);

    @Test
    void buildsDetachedDockerRunCommandWithoutRm() {
        LocalDockerJobLauncher launcher = new LocalDockerJobLauncher(props("/keys/sa.json"), gcp(), statusService, JSON);
        String rawUri = "gs://raw-bucket/" + COURSE_ID + "/" + SECTION_ID + "/f.mp4";

        List<String> command = launcher.buildCommand("transcode-x", COURSE_ID, SECTION_ID, LESSON_ID, rawUri);

        assertThat(command).containsExactly(
                "docker", "run", "-d",
                "--name", "transcode-x",
                "--label", "skilledit.transcode=true",
                "-v", "/keys/sa.json:/tmp/gcp-key.json:ro",
                "-e", "GOOGLE_APPLICATION_CREDENTIALS=/tmp/gcp-key.json",
                "-e", "UPLOAD_CONCURRENCY=4",
                "-e", "COURSE_ID=" + COURSE_ID,
                "-e", "SECTION_ID=" + SECTION_ID,
                "-e", "LESSON_ID=" + LESSON_ID,
                "-e", "RAW_GCS_URI=" + rawUri,
                "-e", "HLS_BUCKET_NAME=hls-bucket",
                "skilledit-worker:local");
    }

    @Test
    void missingKeyFileFailsBeforeRunningDocker() {
        LocalDockerJobLauncher launcher =
                new LocalDockerJobLauncher(props("/definitely/not/here.json"), gcp(), statusService, JSON);

        assertThatThrownBy(() -> launcher.launch(COURSE_ID, SECTION_ID, LESSON_ID, "gs://b/o.mp4"))
                .isInstanceOf(TranscodeLaunchException.class)
                .hasMessageContaining("/definitely/not/here.json");
    }

    @Test
    void nonZeroExitMarksLessonFailedWithLogsAndRemovesContainer(@TempDir Path dir) throws IOException {
        String logs = """
                2026-12-31T12:49:15Z  INFO 1 --- [main] Starting
                2026-12-31T12:49:23Z ERROR 1 --- [main] o.s.boot.SpringApplication : Application run failed
                \tat org.springframework.Foo.bar(Foo.java:1)
                Caused by: java.io.IOException: File does not exist.
                """;
        FakeDockerLauncher launcher = new FakeDockerLauncher(key(dir),
                ok("container-id"), ok("1"), ok(logs), ok(""));

        launcher.launch(COURSE_ID, SECTION_ID, LESSON_ID, "gs://b/o.mp4");

        verify(statusService).markFailed(eq(LESSON_ID), org.mockito.ArgumentMatchers.argThat(msg ->
                msg.startsWith("Transcode worker exited with code 1: ")
                        && msg.contains("Application run failed")
                        && msg.contains("Caused by: java.io.IOException: File does not exist.")
                        && !msg.contains("Foo.java")));
        assertThat(launcher.calls).extracting(c -> c.get(1)).containsExactly("run", "wait", "logs", "rm");
    }

    @Test
    void zeroExitAppliesThePublishedEventFromTheLogs(@TempDir Path dir) throws IOException {
        FakeDockerLauncher launcher = new FakeDockerLauncher(key(dir),
                ok("container-id"), ok("0"), ok(PUBLISHED_READY_LOGS), ok(""));

        launcher.launch(COURSE_ID, SECTION_ID, LESSON_ID, "gs://b/o.mp4");

        ArgumentCaptor<TranscodeEventPayload> captor = ArgumentCaptor.forClass(TranscodeEventPayload.class);
        verify(statusService).applyTranscodeResult(captor.capture());
        assertThat(captor.getValue().lessonId()).isEqualTo(LESSON_ID);
        assertThat(captor.getValue().isReady()).isTrue();
        assertThat(captor.getValue().hlsManifestUrl()).isEqualTo("c/s/l/master.m3u8");
        assertThat(captor.getValue().durationSeconds()).isEqualTo(6);
        verify(statusService, never()).markFailed(any(), any());
        assertThat(launcher.calls).extracting(c -> c.get(1)).containsExactly("run", "wait", "logs", "rm");
    }

    @Test
    void zeroExitWithoutPublishedEventMarksFailed(@TempDir Path dir) throws IOException {
        FakeDockerLauncher launcher = new FakeDockerLauncher(key(dir),
                ok("container-id"), ok("0"), ok("INFO Job succeeded\nINFO Cleaned up workspace"), ok(""));

        launcher.launch(COURSE_ID, SECTION_ID, LESSON_ID, "gs://b/o.mp4");

        verify(statusService).markFailed(LESSON_ID, LocalDockerJobLauncher.NO_EVENT_MESSAGE);
        verify(statusService, never()).applyTranscodeResult(any());
        assertThat(launcher.calls).extracting(c -> c.get(1)).containsExactly("run", "wait", "logs", "rm");
    }

    @Test
    void zeroExitWithUnreadableLogsLeavesStatusAlone(@TempDir Path dir) throws IOException {
        FakeDockerLauncher launcher = new FakeDockerLauncher(key(dir),
                ok("container-id"), ok("0"), new LocalDockerJobLauncher.DockerResult(1, "No such container"), ok(""));

        launcher.launch(COURSE_ID, SECTION_ID, LESSON_ID, "gs://b/o.mp4");

        verify(statusService, never()).markFailed(any(), any());
        verify(statusService, never()).applyTranscodeResult(any());
    }

    @Test
    void zeroExitIgnoresAnEventForAnotherLesson(@TempDir Path dir) throws IOException {
        String otherLesson = PUBLISHED_READY_LOGS.replace(LESSON_ID.toString(), UUID.randomUUID().toString());
        FakeDockerLauncher launcher = new FakeDockerLauncher(key(dir),
                ok("container-id"), ok("0"), ok(otherLesson), ok(""));

        launcher.launch(COURSE_ID, SECTION_ID, LESSON_ID, "gs://b/o.mp4");

        verify(statusService, never()).applyTranscodeResult(any());
        verify(statusService, never()).markFailed(any(), any());
    }

    @Test
    void failedDockerWaitLeavesStatusAloneButRemovesContainer(@TempDir Path dir) throws IOException {
        FakeDockerLauncher launcher = new FakeDockerLauncher(key(dir),
                ok("container-id"), new LocalDockerJobLauncher.DockerResult(1, "No such container"), ok(""));

        launcher.launch(COURSE_ID, SECTION_ID, LESSON_ID, "gs://b/o.mp4");

        verify(statusService, never()).markFailed(any(), any());
        assertThat(launcher.calls).extracting(c -> c.get(1)).containsExactly("run", "wait", "rm");
    }

    @Test
    void failedDockerRunThrowsAndStartsNoWatcher(@TempDir Path dir) throws IOException {
        FakeDockerLauncher launcher = new FakeDockerLauncher(key(dir),
                new LocalDockerJobLauncher.DockerResult(125, "Unable to find image"));

        assertThatThrownBy(() -> launcher.launch(COURSE_ID, SECTION_ID, LESSON_ID, "gs://b/o.mp4"))
                .isInstanceOf(TranscodeLaunchException.class)
                .hasMessageContaining("exited with code 125");
        assertThat(launcher.calls).extracting(c -> c.get(1)).containsExactly("run");
    }

    @Test
    void lastErrorLinesFallsBackToTailWithoutErrorLines() {
        assertThat(LocalDockerJobLauncher.lastErrorLines("a\nb\nc\nd\ne\nf\ng"))
                .isEqualTo("c | d | e | f | g");
        assertThat(LocalDockerJobLauncher.lastErrorLines("  ")).isEqualTo("<no logs>");
    }

    /** Answers docker calls from a script and runs the watcher on the calling thread. */
    private class FakeDockerLauncher extends LocalDockerJobLauncher {
        final List<List<String>> calls = new ArrayList<>();
        private final Deque<DockerResult> answers;

        FakeDockerLauncher(String keyPath, DockerResult... answers) {
            super(props(keyPath), gcp(), statusService, JSON);
            this.answers = new ArrayDeque<>(List.of(answers));
        }

        @Override
        DockerResult runDocker(List<String> command, long timeoutSeconds) {
            calls.add(command);
            return answers.removeFirst();
        }

        @Override
        void startWatcher(Runnable watcher) {
            watcher.run();
        }
    }

    private static LocalDockerJobLauncher.DockerResult ok(String output) {
        return new LocalDockerJobLauncher.DockerResult(0, output);
    }

    private static String key(Path dir) throws IOException {
        return Files.writeString(dir.resolve("key.json"), "{}").toString();
    }

    private static TranscoderProperties props(String keyPath) {
        TranscoderProperties transcoder = new TranscoderProperties();
        transcoder.getLocal().setGcpKeyPath(keyPath);
        return transcoder;
    }

    private static GcpStorageProperties gcp() {
        GcpStorageProperties gcp = new GcpStorageProperties();
        gcp.getStorage().setHlsBucketName("hls-bucket");
        return gcp;
    }
}
