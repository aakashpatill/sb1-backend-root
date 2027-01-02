package io.skilled.skilledit.service.serviceinterface;

import io.skilled.skilledit.dto.request.CreateVideoLessonRequestDto;
import io.skilled.skilledit.dto.request.VideoUploadUrlRequestDto;
import io.skilled.skilledit.dto.response.VideoLessonResponse;
import io.skilled.skilledit.dto.response.VideoUploadUrlResponse;

import java.util.UUID;

public interface LessonVideoService {
    /** Signs an upload URL for a video in this section. Only the course's instructor. Writes nothing to the database. */
    VideoUploadUrlResponse requestUploadUrl(UUID sectionId, VideoUploadUrlRequestDto dto, UUID instructorId);

    /**
     * Verifies the uploaded object and only then creates the VIDEO lesson (status PROCESSING).
     * Transcoding starts after the transaction commits (see TranscodeJobListener).
     * If verification fails, no lesson is created and a rejected object is deleted. Only the course's instructor.
     */
    VideoLessonResponse createVideoLesson(UUID sectionId, CreateVideoLessonRequestDto dto, UUID instructorId);
}
