package io.skilled.skilledit.exception;

import io.skilled.skilledit.dto.response.PublishViolation;
import lombok.Getter;

import java.util.List;

/** The course content does not meet the publish rules (409, with the full list of violations). */
@Getter
public class CoursePublishValidationException extends RuntimeException {
    private final List<PublishViolation> violations;

    public CoursePublishValidationException(List<PublishViolation> violations) {
        super("Course is not ready to publish");
        this.violations = List.copyOf(violations);
    }
}
