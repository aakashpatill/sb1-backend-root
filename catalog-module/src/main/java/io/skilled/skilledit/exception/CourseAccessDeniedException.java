package io.skilled.skilledit.exception;

import java.util.UUID;

/** The caller may not change, or may not view, the course (403). */
public class CourseAccessDeniedException extends RuntimeException {
    public CourseAccessDeniedException(UUID courseId) {
        super("You are not allowed to modify course " + courseId);
    }

    private CourseAccessDeniedException(String message) {
        super(message);
    }

    public static CourseAccessDeniedException forViewing(UUID courseId) {
        return new CourseAccessDeniedException("You are not allowed to view course " + courseId);
    }
}
