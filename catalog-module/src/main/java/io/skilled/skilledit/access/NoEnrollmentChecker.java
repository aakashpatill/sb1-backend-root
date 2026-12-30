package io.skilled.skilledit.access;

import java.util.UUID;

/**
 * Placeholder until enrollment-module exists: nobody is enrolled, unless
 * {@code catalog.dev.allow-all-enrollments=true} (local testing of the learner view).
 *
 * TODO replace with an enrollment-module bean backed by an {@code enrollment} table
 *  ({@code enrollment_id, learner_id, course_id, status, enrolled_at}, unique {@code (learner_id, course_id)}):
 *  {@code enrollmentRepository.existsByLearnerIdAndCourseIdAndStatus(learnerId, courseId, ACTIVE)}.
 */
public class NoEnrollmentChecker implements EnrollmentChecker {

    private final boolean allowAll;

    public NoEnrollmentChecker(boolean allowAll) {
        this.allowAll = allowAll;
    }

    @Override
    public boolean isEnrolled(UUID learnerId, UUID courseId) {
        return allowAll;
    }
}
