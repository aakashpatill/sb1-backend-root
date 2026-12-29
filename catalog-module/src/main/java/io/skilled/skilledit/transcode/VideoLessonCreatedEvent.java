package io.skilled.skilledit.transcode;

import java.util.UUID;

/** Published when a VIDEO lesson is saved; rawGcsUri is gs://{raw-video-bucket}/{objectPath}. */
public record VideoLessonCreatedEvent(UUID courseId, UUID sectionId, UUID lessonId, String rawGcsUri) {
}
