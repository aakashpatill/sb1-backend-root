package io.skilled.skilledit.domain;

import io.skilled.skilledit.internal.LessonType;
import io.skilled.skilledit.internal.VideoStatus;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.BatchSize;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

    @Entity
    @Table
    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public class Lesson {

        /** Column length of transcode_error_message. */
        public static final int MAX_ERROR_MESSAGE_LENGTH = 2000;

        @Id
        @GeneratedValue(strategy = GenerationType.UUID)
        @Column(name = "lesson_id", updatable = false, nullable = false)
        private UUID lessonId;

        @ManyToOne(fetch = FetchType.LAZY)
        @JoinColumn(name = "section_id", nullable = false)
        private Section section;

        @Column(name = "title", nullable = false)
        private String title;

        @Enumerated(EnumType.STRING)
        @Column(name = "lesson_type", nullable = false, length = 50)
        private LessonType lessonType;

        @Column(name = "display_order", nullable = false)
        private Integer displayOrder;

        @Column(name = "duration_minutes")
        @Builder.Default
        private Integer durationMinutes = 0;

        @Column(name = "is_preview")
        @Builder.Default
        private Boolean isPreview = false;

        @Column(name = "body_text", columnDefinition = "TEXT")
        private String bodyText;

        @Column(name = "youtube_url", columnDefinition = "TEXT")
        private String youtubeUrl;

        // GCP Transcoding pipeline fields
        @Column(name = "raw_video_gcs_uri", columnDefinition = "TEXT")
        private String rawVideoGcsUri;

        @Column(name = "raw_video_size_bytes")
        private Long rawVideoSizeBytes;

        @Column(name = "raw_video_content_type", length = 100)
        private String rawVideoContentType;

        /** Object key of master.m3u8 inside the HLS bucket: {courseId}/{sectionId}/{lessonId}/master.m3u8 */
        @Column(name = "hls_manifest_url", columnDefinition = "TEXT")
        private String hlsManifestUrl;

        @Enumerated(EnumType.STRING)
        @Column(name = "video_status", length = 50)
        private VideoStatus videoStatus;

        @Column(name = "duration_seconds")
        private Integer durationSeconds;

        @Column(name = "transcode_error_message", length = MAX_ERROR_MESSAGE_LENGTH)
        private String transcodeErrorMessage;

        @Column(name = "created_at", updatable = false)
        private Instant createdAt;

        @Column(name = "updated_at")
        private Instant updatedAt;

        @BatchSize(size = 50)
        @OneToMany(mappedBy = "lesson", cascade = CascadeType.ALL, orphanRemoval = true)
        @OrderBy("displayOrder ASC")
        @Builder.Default
        private List<QuizQuestion> quizQuestions = new ArrayList<>();

        @PrePersist
        protected void onCreate() {
            this.createdAt = Instant.now();
            this.updatedAt = Instant.now();
        }

        @PreUpdate
        protected void onUpdate() {
            this.updatedAt = Instant.now();
        }

        public void addQuizQuestion(QuizQuestion question){
            quizQuestions.add(question);
            question.setLesson(this);
        }
    }
