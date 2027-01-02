package io.skilled.skilledit.enrollment.exception;

import io.skilled.skilledit.exception.ResourceNotFoundException;

import java.util.UUID;

public class EnrollmentNotFoundException extends ResourceNotFoundException {
    public EnrollmentNotFoundException(UUID enrollmentId) {
        super("Enrollment not found with ID: " + enrollmentId);
    }
}
