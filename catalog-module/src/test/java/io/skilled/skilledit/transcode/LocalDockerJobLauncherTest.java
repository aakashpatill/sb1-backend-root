package io.skilled.skilledit.transcode;

import io.skilled.skilledit.properties.GcpStorageProperties;
import io.skilled.skilledit.properties.TranscoderProperties;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class LocalDockerJobLauncherTest {

    private static final UUID COURSE_ID = UUID.fromString("11111111-1111-1111-1111-111111111111");
    private static final UUID SECTION_ID = UUID.fromString("22222222-2222-2222-2222-222222222222");
    private static final UUID LESSON_ID = UUID.fromString("33333333-3333-3333-3333-333333333333");

    @Test
    void buildsDetachedDockerRunCommand() {
        LocalDockerJobLauncher launcher = launcher("/keys/sa.json");
        String rawUri = "gs://raw-bucket/" + COURSE_ID + "/" + SECTION_ID + "/f.mp4";

        List<String> command = launcher.buildCommand("transcode-x", COURSE_ID, SECTION_ID, LESSON_ID, rawUri);

        assertThat(command).containsExactly(
                "docker", "run", "--rm", "-d",
                "--name", "transcode-x",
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
        LocalDockerJobLauncher launcher = launcher("/definitely/not/here.json");

        assertThatThrownBy(() -> launcher.launch(COURSE_ID, SECTION_ID, LESSON_ID, "gs://b/o.mp4"))
                .isInstanceOf(TranscodeLaunchException.class)
                .hasMessageContaining("/definitely/not/here.json");
    }

    private static LocalDockerJobLauncher launcher(String keyPath) {
        TranscoderProperties transcoder = new TranscoderProperties();
        transcoder.getLocal().setGcpKeyPath(keyPath);
        GcpStorageProperties gcp = new GcpStorageProperties();
        gcp.getStorage().setHlsBucketName("hls-bucket");
        return new LocalDockerJobLauncher(transcoder, gcp);
    }
}
