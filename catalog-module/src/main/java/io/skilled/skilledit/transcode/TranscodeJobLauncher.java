package io.skilled.skilledit.transcode;

import java.util.UUID;

/** Starts the HLS transcoding worker for one lesson. Returns once the job is started, not when it finishes. */
public interface TranscodeJobLauncher {

    /** @throws TranscodeLaunchException if the job could not be started */
    void launch(UUID courseId, UUID sectionId, UUID lessonId, String rawGcsUri);
}
