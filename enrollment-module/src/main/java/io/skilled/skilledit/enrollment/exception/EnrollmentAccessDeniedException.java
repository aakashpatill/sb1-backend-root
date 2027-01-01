package io.skilled.skilledit.enrollment.exception;

/** The caller may not do this with enrollments (403). */
public class EnrollmentAccessDeniedException extends RuntimeException {
    public EnrollmentAccessDeniedException(String message) {
        super(message);
    }
}
