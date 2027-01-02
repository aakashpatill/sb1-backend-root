package io.skilled.skilledit.service.serviceinterface;

import io.skilled.skilledit.dto.request.CreateCategoryRequestDto;
import io.skilled.skilledit.dto.request.CreateCourseRequestDto;
import io.skilled.skilledit.dto.response.CourseResponseDto;

import org.jspecify.annotations.Nullable;

import java.util.UUID;

public interface CourseService {
    CourseResponseDto createCourse(CreateCourseRequestDto requestDto, UUID instructorId);

    /** A PUBLISHED course, or a course in any status for its owner ({@code viewerId} null when anonymous). */
    CourseResponseDto getCourseById(UUID courseId, @Nullable UUID viewerId);

    /**
     * DRAFT -> PUBLISHED. Requires at least one section, a lesson in every section and every VIDEO
     * lesson READY; otherwise throws CoursePublishValidationException. Already PUBLISHED is a no-op.
     */
    CourseResponseDto publishCourse(UUID courseId, UUID instructorId);

    /** PUBLISHED -> DRAFT. Already DRAFT is a no-op. */
    CourseResponseDto unpublishCourse(UUID courseId, UUID instructorId);

    /** Admin takedown: PUBLISHED -> DRAFT whoever owns the course. Same status rules as {@link #unpublishCourse}. */
    CourseResponseDto adminUnpublishCourse(UUID courseId, UUID adminId);
}
