package io.skilled.skilledit.service.serviceinterface;

import io.skilled.skilledit.dto.request.CreateCategoryRequestDto;
import io.skilled.skilledit.dto.request.CreateCourseRequestDto;
import io.skilled.skilledit.dto.response.CourseResponseDto;

import java.util.UUID;

public interface CourseService {
    CourseResponseDto createCourse(CreateCourseRequestDto requestDto, UUID teacherId);
    CourseResponseDto getCourseById(UUID courseId);

    /**
     * DRAFT -> PUBLISHED. Requires at least one section, a lesson in every section and every VIDEO
     * lesson READY; otherwise throws CoursePublishValidationException. Already PUBLISHED is a no-op.
     */
    CourseResponseDto publishCourse(UUID courseId, UUID teacherId);

    /** PUBLISHED -> DRAFT. Already DRAFT is a no-op. */
    CourseResponseDto unpublishCourse(UUID courseId, UUID teacherId);
}
