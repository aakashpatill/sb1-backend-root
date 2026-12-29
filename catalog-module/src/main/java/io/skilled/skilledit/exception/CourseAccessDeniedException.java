package io.skilled.skilledit.exception;

import java.util.UUID;

/** The caller is not the teacher who owns the course (403). */
public class CourseAccessDeniedException extends RuntimeException {
    public CourseAccessDeniedException(UUID courseId) {
        super("You are not allowed to modify course " + courseId);
    }
}
