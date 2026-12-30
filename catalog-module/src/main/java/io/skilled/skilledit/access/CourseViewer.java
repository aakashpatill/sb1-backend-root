package io.skilled.skilledit.access;

import java.util.Objects;
import java.util.UUID;

/**
 * Who is looking at a course's content. Built by controllers from the {@code X-Teacher-Id} /
 * {@code X-Student-Id} headers until authentication exists; only that construction changes then.
 */
public record CourseViewer(UUID userId, Role role) {

    public enum Role { TEACHER, STUDENT }

    public CourseViewer {
        Objects.requireNonNull(userId, "userId");
        Objects.requireNonNull(role, "role");
    }

    public static CourseViewer teacher(UUID teacherId) {
        return new CourseViewer(teacherId, Role.TEACHER);
    }

    public static CourseViewer student(UUID studentId) {
        return new CourseViewer(studentId, Role.STUDENT);
    }

    public boolean isTeacher() {
        return role == Role.TEACHER;
    }
}
