package io.skilled.skilledit.transcode;

import io.skilled.skilledit.domain.Lesson;
import io.skilled.skilledit.internal.VideoStatus;
import io.skilled.skilledit.repository.LessonRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;
import java.util.UUID;

/** Writes transcoding results to the lesson. Separate bean so the @Transactional proxies apply. */
@Slf4j
@Service
@RequiredArgsConstructor
public class LessonTranscodeStatusService {

    static final String DEFAULT_FAILURE_MESSAGE = "Transcoding failed";

    public enum Outcome { APPLIED, LESSON_NOT_FOUND, DUPLICATE_IGNORED }

    private final LessonRepository lessonRepository;

    /**
     * Marks the lesson FAILED in its own transaction. REQUIRES_NEW because this runs from an
     * AFTER_COMMIT listener, where the finished request transaction is still bound to the thread.
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void markFailed(UUID lessonId, String errorMessage) {
        Optional<Lesson> found = lessonRepository.findById(lessonId);
        if (found.isEmpty()) {
            log.warn("Cannot mark lesson {} FAILED: lesson not found", lessonId);
            return;
        }
        Lesson lesson = found.get();
        if (lesson.getVideoStatus() == VideoStatus.READY) {
            log.warn("Lesson {} is already READY; not marking it FAILED ({})", lessonId, errorMessage);
            return;
        }
        applyFailure(lesson, errorMessage);
    }

    /** Applies a worker event. Idempotent: READY is terminal, so redelivered or late events change nothing. */
    @Transactional
    public Outcome applyTranscodeResult(TranscodeEventPayload event) {
        Optional<Lesson> found = lessonRepository.findById(event.lessonId());
        if (found.isEmpty()) {
            log.warn("Transcode event {} for unknown lesson {} (course {}); ignoring",
                    event.status(), event.lessonId(), event.courseId());
            return Outcome.LESSON_NOT_FOUND;
        }

        Lesson lesson = found.get();
        if (lesson.getVideoStatus() == VideoStatus.READY) {
            log.info("Lesson {} is already READY; ignoring {} event", lesson.getLessonId(), event.status());
            return Outcome.DUPLICATE_IGNORED;
        }

        if (event.isReady()) {
            lesson.setVideoStatus(VideoStatus.READY);
            lesson.setHlsManifestUrl(event.hlsManifestUrl());
            lesson.setDurationSeconds(event.durationSeconds());
            if (event.durationSeconds() != null) {
                lesson.setDurationMinutes((int) Math.ceil(event.durationSeconds() / 60.0));
            }
            lesson.setTranscodeErrorMessage(null);
            lessonRepository.save(lesson);
            log.info("Lesson {} is READY: manifest {}, {}s",
                    lesson.getLessonId(), event.hlsManifestUrl(), event.durationSeconds());
        } else if (event.isFailed()) {
            applyFailure(lesson, event.errorMessage());
        } else {
            throw new IllegalArgumentException("Unsupported transcode status: " + event.status());
        }
        return Outcome.APPLIED;
    }

    private void applyFailure(Lesson lesson, String errorMessage) {
        String message = truncate(errorMessage == null || errorMessage.isBlank() ? DEFAULT_FAILURE_MESSAGE : errorMessage);
        lesson.setVideoStatus(VideoStatus.FAILED);
        lesson.setTranscodeErrorMessage(message);
        lessonRepository.save(lesson);
        log.warn("Lesson {} transcoding FAILED: {}", lesson.getLessonId(), message);
    }

    static String truncate(String message) {
        return message.length() <= Lesson.MAX_ERROR_MESSAGE_LENGTH
                ? message
                : message.substring(0, Lesson.MAX_ERROR_MESSAGE_LENGTH);
    }
}
