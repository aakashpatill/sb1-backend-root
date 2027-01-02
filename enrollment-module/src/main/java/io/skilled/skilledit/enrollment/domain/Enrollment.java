package io.skilled.skilledit.enrollment.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;
import java.util.UUID;

/**
 * A learner's access to one course. The course is referenced by ID only (not a JPA relation), so this
 * module stays loosely coupled to the catalog's entities.
 */
@Entity
@Table(name = "enrollments")
@Getter
@Setter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Enrollment {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "enrollment_id", updatable = false, nullable = false)
    private UUID enrollmentId;

    @Column(name = "learner_id", nullable = false, updatable = false)
    private UUID learnerId;

    @Column(name = "course_id", nullable = false, updatable = false)
    private UUID courseId;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private EnrollmentStatus status;

    @Column(name = "requested_at", nullable = false)
    private Instant requestedAt;

    @Column(name = "reviewed_by")
    private UUID reviewedBy;

    @Column(name = "reviewed_at")
    private Instant reviewedAt;

    @Column(name = "rejection_reason", length = 500)
    private String rejectionReason;

    public static Enrollment request(UUID learnerId, UUID courseId) {
        Enrollment enrollment = new Enrollment();
        enrollment.learnerId = learnerId;
        enrollment.courseId = courseId;
        enrollment.markRequested();
        return enrollment;
    }

    /** A new request, or a fresh one after a rejection or revocation. */
    public void markRequested() {
        status = EnrollmentStatus.PENDING;
        requestedAt = Instant.now();
        reviewedBy = null;
        reviewedAt = null;
        rejectionReason = null;
    }

    public void approve(UUID reviewerId) {
        review(EnrollmentStatus.APPROVED, reviewerId, null);
    }

    public void reject(UUID reviewerId, String reason) {
        review(EnrollmentStatus.REJECTED, reviewerId, reason);
    }

    /** Takes an approved learner's access away; they may ask again. */
    public void revoke(UUID reviewerId, String reason) {
        review(EnrollmentStatus.REVOKED, reviewerId, reason);
    }

    private void review(EnrollmentStatus newStatus, UUID reviewerId, String reason) {
        status = newStatus;
        reviewedBy = reviewerId;
        reviewedAt = Instant.now();
        rejectionReason = reason;
    }
}
