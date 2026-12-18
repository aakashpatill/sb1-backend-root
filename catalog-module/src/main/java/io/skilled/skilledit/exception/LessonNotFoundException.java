package io.skilled.skilledit.exception;

import java.util.UUID;

public class LessonNotFoundException extends ResourceNotFoundException {
    public LessonNotFoundException(UUID lessonId) {
        super("Lesson not found with ID: " + lessonId);
    }
}
