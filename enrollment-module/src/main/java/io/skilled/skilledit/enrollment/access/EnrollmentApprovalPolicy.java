package io.skilled.skilledit.enrollment.access;

import io.skilled.skilledit.domain.Course;
import io.skilled.skilledit.enrollment.config.EnrollmentProperties;
import io.skilled.skilledit.enrollment.exception.EnrollmentAccessDeniedException;
import io.skilled.skilledit.exception.CourseAccessDeniedException;
import io.skilled.skilledit.security.AuthenticatedUser;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.UUID;

/**
 * Who may review enrollments. Admins always; a course's own instructor only when
 * {@code skilledit.enrollment.allow-instructor-approval} is on. Turning it on needs no API change.
 */
@Component
@RequiredArgsConstructor
public class EnrollmentApprovalPolicy {

    private final EnrollmentProperties properties;

    /** Which enrollments a reviewer may list. */
    public sealed interface ReviewScope {
        record AllCourses() implements ReviewScope {
        }

        record CoursesOf(UUID instructorId) implements ReviewScope {
        }
    }

    public void requireCanReview(AuthenticatedUser reviewer, Course course) {
        if (reviewer.isAdmin()) {
            return;
        }
        if (instructorsMayReview(reviewer) && course.getInstructorId().equals(reviewer.userId())) {
            return;
        }
        throw new CourseAccessDeniedException(course.getCourseId());
    }

    public ReviewScope scopeForListing(AuthenticatedUser reviewer) {
        if (reviewer.isAdmin()) {
            return new ReviewScope.AllCourses();
        }
        if (instructorsMayReview(reviewer)) {
            return new ReviewScope.CoursesOf(reviewer.userId());
        }
        throw new EnrollmentAccessDeniedException("Only admins can review enrollments");
    }

    private boolean instructorsMayReview(AuthenticatedUser reviewer) {
        return properties.isAllowInstructorApproval() && reviewer.isInstructor();
    }
}
