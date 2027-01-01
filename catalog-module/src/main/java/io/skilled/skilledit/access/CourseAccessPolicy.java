package io.skilled.skilledit.access;

import io.skilled.skilledit.domain.Course;
import io.skilled.skilledit.domain.Lesson;
import io.skilled.skilledit.exception.CourseAccessDeniedException;
import io.skilled.skilledit.exception.CourseNotFoundException;
import io.skilled.skilledit.internal.CourseStatus;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.Nullable;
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

    /** Whether {@code userId} (null for anonymous callers) is the course's instructor. */
    public boolean isOwner(Course course, @Nullable UUID userId) {
        return userId != null && course.getInstructorId().equals(userId);
    }

    /** Authoring actions (publish, unpublish, sections, lessons, ...): only the owning instructor. */
    public void requireOwner(Course course, UUID instructorId) {
        if (!isOwner(course, instructorId)) {
            throw new CourseAccessDeniedException(course.getCourseId());
        }
    }

    /**
     * Public catalog reads (course details, section outline): only {@code PUBLISHED} courses, unless the
     * caller owns the course. Anything else is reported as not found, so unpublished courses are not revealed.
     */
    public void requirePubliclyVisible(Course course, @Nullable UUID viewerId) {
        if (course.getStatus() != CourseStatus.PUBLISHED && !isOwner(course, viewerId)) {
            throw new CourseNotFoundException(course.getCourseId());
        }
    }

    /**
     * Streaming a lesson's video. Decided from the course and the caller, never from the caller's account
     * roles: an instructor may own one course and be enrolled as a learner in another. In order:
     * <ol>
     *   <li>The owner may stream in any status (preview).</li>
     *   <li>A {@code DRAFT} course is not found for everyone else.</li>
     *   <li>A preview lesson of a {@code PUBLISHED} course is open to anyone, anonymous included.</li>
     *   <li>An enrolled user may stream a {@code PUBLISHED} or {@code ARCHIVED} course.</li>
     *   <li>Anyone else is forbidden.</li>
     * </ol>
     */
    public void requireCanStream(Course course, Lesson lesson, @Nullable UUID userId) {
        if (isOwner(course, userId)) {
            return;
        }
        if (course.getStatus() == CourseStatus.DRAFT) {
            throw new CourseNotFoundException(course.getCourseId());
        }
        if (Boolean.TRUE.equals(lesson.getIsPreview()) && course.getStatus() == CourseStatus.PUBLISHED) {
            return;
        }
        if (userId != null && enrollmentChecker.isEnrolled(userId, course.getCourseId())) {
            return;
        }
        throw CourseAccessDeniedException.forViewing(course.getCourseId());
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
