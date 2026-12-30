package io.skilled.skilledit.access;

import java.util.Objects;
import java.util.UUID;

/**
 * Who is looking at a course's content. Built by controllers from the {@code X-Instructor-Id} /
 * {@code X-Learner-Id} headers until authentication exists; only that construction changes then.
 */
public record CourseViewer(UUID userId, Role role) {

    public enum Role { INSTRUCTOR, LEARNER }

    public CourseViewer {
        Objects.requireNonNull(userId, "userId");
        Objects.requireNonNull(role, "role");
    }

    public static CourseViewer instructor(UUID instructorId) {
        return new CourseViewer(instructorId, Role.INSTRUCTOR);
    }

    public static CourseViewer learner(UUID learnerId) {
        return new CourseViewer(learnerId, Role.LEARNER);
    }

    public boolean isInstructor() {
        return role == Role.INSTRUCTOR;
    }
}
