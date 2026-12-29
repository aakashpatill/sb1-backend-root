package io.skilled.skilledit.transcode;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

/** Starts the transcoding worker only after the lesson row has been committed. */
@Slf4j
@Component
@RequiredArgsConstructor
public class TranscodeJobListener {

    private final TranscodeJobLauncher jobLauncher;
    private final LessonTranscodeStatusService statusService;

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onVideoLessonCreated(VideoLessonCreatedEvent event) {
        try {
            jobLauncher.launch(event.courseId(), event.sectionId(), event.lessonId(), event.rawGcsUri());
        } catch (RuntimeException ex) {
            log.error("Failed to start transcoding for lesson {} ({})", event.lessonId(), event.rawGcsUri(), ex);
            // Never let this escape: the lesson is already committed and the HTTP response is 201.
            try {
                statusService.markFailed(event.lessonId(), "Failed to start transcoding job: " + ex.getMessage());
            } catch (RuntimeException markEx) {
                log.error("Could not mark lesson {} FAILED; it stays PROCESSING", event.lessonId(), markEx);
            }
        }
    }
}
