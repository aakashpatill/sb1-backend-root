package io.skilled.skilledit.access;

import java.util.UUID;

/**
 * Answers whether a learner may access a course they bought or joined. Owned by the catalog module so
 * it does not depend on enrollment-module (which will depend on catalog); enrollment-module provides
 * the real bean, and {@link NoEnrollmentChecker} stands in until then.
 */
public interface EnrollmentChecker {
    boolean isEnrolled(UUID learnerId, UUID courseId);
}
