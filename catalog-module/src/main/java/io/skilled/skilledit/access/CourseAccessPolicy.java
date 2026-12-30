package io.skilled.skilledit.access;

import io.skilled.skilledit.domain.Course;
import io.skilled.skilledit.exception.CourseAccessDeniedException;
import io.skilled.skilledit.exception.CourseNotFoundException;
import io.skilled.skilledit.internal.CourseStatus;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.UUID;

/**
 * The one place that decides who may see or change a course. Used by the course content endpoints
 * and by the HLS playback proxy, so a video can never be watched by someone who cannot see its course.
 */
@Component
@RequiredArgsConstructor
public class CourseAccessPolicy {

    private final EnrollmentChecker enrollmentChecker;

    /** Authoring actions (publish, unpublish, ...): only the owning instructor. */
    public void requireOwner(Course course, UUID instructorId) {
        if (!course.getInstructorId().equals(instructorId)) {
            throw new CourseAccessDeniedException(course.getCourseId());
        }
    }

    /**
     * Viewing the course as a learner.
     * <ul>
     *   <li>Instructor: only the owner, in any status (this is preview).</li>
     *   <li>Learner: the course must be PUBLISHED or ARCHIVED and the learner enrolled. A DRAFT
     *       course is reported as not found, so unpublished courses are not revealed.</li>
     * </ul>
     */
    public void requireCanView(Course course, CourseViewer viewer) {
        if (viewer.isInstructor()) {
            if (!course.getInstructorId().equals(viewer.userId())) {
                throw CourseAccessDeniedException.forViewing(course.getCourseId());
            }
            return;
        }
        if (course.getStatus() == CourseStatus.DRAFT) {
            throw new CourseNotFoundException(course.getCourseId());
        }
        if (!enrollmentChecker.isEnrolled(viewer.userId(), course.getCourseId())) {
            throw CourseAccessDeniedException.forViewing(course.getCourseId());
        }
    }
}
