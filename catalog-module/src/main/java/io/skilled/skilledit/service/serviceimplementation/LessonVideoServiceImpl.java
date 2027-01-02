package io.skilled.skilledit.service.serviceimplementation;

import com.google.cloud.storage.Blob;
import io.skilled.skilledit.access.CourseAccessPolicy;
import io.skilled.skilledit.domain.Lesson;
import io.skilled.skilledit.domain.Section;
import io.skilled.skilledit.dto.request.CreateVideoLessonRequestDto;
import io.skilled.skilledit.dto.request.VideoUploadUrlRequestDto;
import io.skilled.skilledit.dto.response.VideoLessonResponse;
import io.skilled.skilledit.dto.response.VideoUploadUrlResponse;
import io.skilled.skilledit.exception.SectionNotFoundException;
import io.skilled.skilledit.exception.UnsupportedVideoTypeException;
import io.skilled.skilledit.exception.VideoAlreadyAttachedException;
import io.skilled.skilledit.exception.VideoNotUploadedException;
import io.skilled.skilledit.exception.VideoTooLargeException;
import io.skilled.skilledit.internal.LessonType;
import io.skilled.skilledit.internal.VideoStatus;
import io.skilled.skilledit.repository.LessonRepository;
import io.skilled.skilledit.repository.SectionRepository;
import io.skilled.skilledit.service.serviceinterface.LessonVideoService;
import io.skilled.skilledit.service.serviceinterface.VideoStorageService;
import io.skilled.skilledit.transcode.VideoLessonCreatedEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class LessonVideoServiceImpl implements LessonVideoService {

    private final LessonRepository lessonRepository;
    private final SectionRepository sectionRepository;
    private final VideoStorageService videoStorageService;
    private final ApplicationEventPublisher eventPublisher;
    private final CourseAccessPolicy courseAccessPolicy;

    @Override
    @Transactional(readOnly = true)
    public VideoUploadUrlResponse requestUploadUrl(UUID sectionId, VideoUploadUrlRequestDto dto, UUID instructorId) {
        Section section = findOwnedSection(sectionId, instructorId);
        return videoStorageService.generateVideoUploadUrl(
                section.getCourse().getCourseId(), sectionId,
                dto.fileName(), dto.contentType(), dto.sizeBytes());
    }

    @Override
    @Transactional
    public VideoLessonResponse createVideoLesson(UUID sectionId, CreateVideoLessonRequestDto dto, UUID instructorId) {
        Section section = findOwnedSection(sectionId, instructorId);
        String objectPath = dto.objectPath().trim();

        // Only accept objects under the prefix we sign URLs for in this section.
        String expectedPrefix = videoStorageService.videoUploadPrefix(section.getCourse().getCourseId(), sectionId);
        if (!objectPath.startsWith(expectedPrefix) || objectPath.contains("..")) {
            throw new IllegalArgumentException(
                    "objectPath was not issued by an upload URL for section " + sectionId);
        }
        // Checked before any delete below, so a rejected request can never remove another lesson's video.
        if (lessonRepository.existsByRawVideoGcsUri(objectPath)) {
            throw new VideoAlreadyAttachedException(objectPath);
        }

        Blob blob = videoStorageService.getUploadedVideo(objectPath);
        if (blob == null || blob.getSize() == null || blob.getSize() == 0) {
            throw new VideoNotUploadedException(
                    "No uploaded video found at " + objectPath + ". Finish the upload, then create the lesson.");
        }

        long sizeBytes = blob.getSize();
        long maxSizeBytes = videoStorageService.getMaxVideoSizeBytes();
        if (sizeBytes > maxSizeBytes) {
            rejectUpload(objectPath);
            throw new VideoTooLargeException(sizeBytes, maxSizeBytes);
        }

        String contentType;
        try {
            contentType = videoStorageService.normalizeVideoContentType(blob.getContentType());
        } catch (UnsupportedVideoTypeException ex) {
            rejectUpload(objectPath);
            throw ex;
        }

        Lesson lesson = Lesson.builder()
                .title(dto.title().trim())
                .lessonType(LessonType.VIDEO)
                .displayOrder(section.getLessons().size() + 1)
                .videoStatus(VideoStatus.PROCESSING)
                .rawVideoGcsUri(objectPath)
                .rawVideoSizeBytes(sizeBytes)
                .rawVideoContentType(contentType)
                .build();
        section.addLesson(lesson);
        Lesson saved = lessonRepository.save(lesson);

        // Handled AFTER_COMMIT, so the worker only starts once this lesson row exists in the database.
        UUID courseId = section.getCourse().getCourseId();
        eventPublisher.publishEvent(new VideoLessonCreatedEvent(
                courseId, sectionId, saved.getLessonId(), videoStorageService.toGcsUri(objectPath)));

        log.info("Created video lesson {} in section {} for object {}", saved.getLessonId(), sectionId, objectPath);
        return new VideoLessonResponse(
                saved.getLessonId(), sectionId, saved.getTitle(), saved.getDisplayOrder(),
                saved.getVideoStatus(), objectPath, sizeBytes, contentType);
    }

    private Section findOwnedSection(UUID sectionId, UUID instructorId) {
        Section section = sectionRepository.findById(sectionId)
                .orElseThrow(() -> new SectionNotFoundException(sectionId));
        courseAccessPolicy.requireOwner(section.getCourse(), instructorId);
        return section;
    }

    private void rejectUpload(String objectPath) {
        videoStorageService.deleteVideo(objectPath);
        log.warn("Rejected uploaded video {}", objectPath);
    }
}
