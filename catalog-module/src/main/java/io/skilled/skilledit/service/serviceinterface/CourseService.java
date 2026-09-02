package io.skilled.skilledit.service.serviceinterface;

import io.skilled.skilledit.dto.request.CreateCategoryRequestDto;
import io.skilled.skilledit.dto.request.CreateCourseRequestDto;
import io.skilled.skilledit.dto.response.CourseResponseDto;

import java.util.UUID;

public interface CourseService {
    CourseResponseDto createCourse(CreateCourseRequestDto requestDto, UUID teacherId);
    CourseResponseDto getCourseById(UUID courseId);
}
