package io.skilled.skilledit.transcode;

import io.skilled.skilledit.domain.Lesson;
import io.skilled.skilledit.internal.VideoStatus;
import io.skilled.skilledit.repository.LessonRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class LessonTranscodeStatusServiceTest {

    private static final UUID COURSE_ID = UUID.randomUUID();
    private static final UUID LESSON_ID = UUID.randomUUID();

    @Mock
    private LessonRepository lessonRepository;

    @InjectMocks
    private LessonTranscodeStatusService service;

    private Lesson lesson;

    @BeforeEach
    void setUp() {
        lesson = Lesson.builder().lessonId(LESSON_ID).videoStatus(VideoStatus.PROCESSING)
                .transcodeErrorMessage("old error").build();
    }

    @Test
    void readyEventStoresManifestAndDuration() {
        when(lessonRepository.findById(LESSON_ID)).thenReturn(Optional.of(lesson));

        var outcome = service.applyTranscodeResult(event("READY", "c/s/l/master.m3u8", 61, null));

        assertThat(outcome).isEqualTo(LessonTranscodeStatusService.Outcome.APPLIED);
        assertThat(lesson.getVideoStatus()).isEqualTo(VideoStatus.READY);
        assertThat(lesson.getHlsManifestUrl()).isEqualTo("c/s/l/master.m3u8");
        assertThat(lesson.getDurationSeconds()).isEqualTo(61);
        assertThat(lesson.getDurationMinutes()).isEqualTo(2);
        assertThat(lesson.getTranscodeErrorMessage()).isNull();
        verify(lessonRepository).save(lesson);
    }

    @Test
    void failedEventStoresTruncatedMessage() {
        when(lessonRepository.findById(LESSON_ID)).thenReturn(Optional.of(lesson));

        service.applyTranscodeResult(event("FAILED", null, null, "x".repeat(5000)));

        assertThat(lesson.getVideoStatus()).isEqualTo(VideoStatus.FAILED);
        assertThat(lesson.getTranscodeErrorMessage()).hasSize(Lesson.MAX_ERROR_MESSAGE_LENGTH);
        verify(lessonRepository).save(lesson);
    }

    @Test
    void failedEventWithoutMessageUsesDefault() {
        when(lessonRepository.findById(LESSON_ID)).thenReturn(Optional.of(lesson));

        service.applyTranscodeResult(event("FAILED", null, null, null));

        assertThat(lesson.getTranscodeErrorMessage()).isEqualTo(LessonTranscodeStatusService.DEFAULT_FAILURE_MESSAGE);
    }

    @Test
    void duplicateReadyIsIgnored() {
        lesson.setVideoStatus(VideoStatus.READY);
        lesson.setHlsManifestUrl("first/master.m3u8");
        when(lessonRepository.findById(LESSON_ID)).thenReturn(Optional.of(lesson));

        var outcome = service.applyTranscodeResult(event("READY", "second/master.m3u8", 6, null));

        assertThat(outcome).isEqualTo(LessonTranscodeStatusService.Outcome.DUPLICATE_IGNORED);
        assertThat(lesson.getHlsManifestUrl()).isEqualTo("first/master.m3u8");
        verify(lessonRepository, never()).save(any());
    }

    @Test
    void lateFailedAfterReadyIsIgnored() {
        lesson.setVideoStatus(VideoStatus.READY);
        when(lessonRepository.findById(LESSON_ID)).thenReturn(Optional.of(lesson));

        var outcome = service.applyTranscodeResult(event("FAILED", null, null, "boom"));

        assertThat(outcome).isEqualTo(LessonTranscodeStatusService.Outcome.DUPLICATE_IGNORED);
        assertThat(lesson.getVideoStatus()).isEqualTo(VideoStatus.READY);
        verify(lessonRepository, never()).save(any());
    }

    @Test
    void unknownLessonIsReportedNotThrown() {
        when(lessonRepository.findById(LESSON_ID)).thenReturn(Optional.empty());

        var outcome = service.applyTranscodeResult(event("READY", "k", 6, null));

        assertThat(outcome).isEqualTo(LessonTranscodeStatusService.Outcome.LESSON_NOT_FOUND);
        verify(lessonRepository, never()).save(any());
    }

    @Test
    void markFailedSetsStatusAndMessage() {
        when(lessonRepository.findById(LESSON_ID)).thenReturn(Optional.of(lesson));

        service.markFailed(LESSON_ID, "Failed to start transcoding job: docker not running");

        assertThat(lesson.getVideoStatus()).isEqualTo(VideoStatus.FAILED);
        assertThat(lesson.getTranscodeErrorMessage()).contains("docker not running");
        verify(lessonRepository).save(lesson);
    }

    private static TranscodeEventPayload event(String status, String manifest, Integer seconds, String error) {
        return new TranscodeEventPayload(COURSE_ID, LESSON_ID, status, manifest, seconds, error);
    }
}
