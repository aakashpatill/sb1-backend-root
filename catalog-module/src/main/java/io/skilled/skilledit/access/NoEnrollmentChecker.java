package io.skilled.skilledit.access;

import java.util.UUID;

/**
 * Fallback for running catalog-module without enrollment-module (which provides the real
 * {@code JpaEnrollmentChecker}): nobody is enrolled, unless {@code catalog.dev.allow-all-enrollments=true}.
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
