package io.skilled.skilledit.access;

import java.util.Objects;
import java.util.UUID;

/**
 * Who is looking at a course's content, and in which capacity. Built by controllers from the authenticated
 * user; the endpoint decides the role (instructor preview or learner view), not the user's account roles.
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
