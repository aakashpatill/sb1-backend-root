package io.skilled.skilledit.service.serviceinterface;

import io.skilled.skilledit.access.CourseViewer;
import io.skilled.skilledit.dto.response.CourseContentDto;

import java.util.UUID;

/** The learner view of a course, shared by instructor preview and enrolled learners. */
public interface CourseContentService {

    /**
     * Returns the course with its full curriculum if {@code viewer} may view it
     * (see {@link io.skilled.skilledit.access.CourseAccessPolicy#requireCanView}).
     */
    CourseContentDto getCourseContent(UUID courseId, CourseViewer viewer);
}
