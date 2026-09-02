package io.skilled.skilledit.exception;

import java.util.UUID;

public class CourseNotFoundException extends ResourceNotFoundException {
    public CourseNotFoundException(UUID courseId) {

        super("Course not found with ID: " + courseId);
    }
}
