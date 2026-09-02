package io.skilled.skilledit.mapper;

import io.skilled.skilledit.domain.Course;
import io.skilled.skilledit.dto.request.CreateCourseRequestDto;
import io.skilled.skilledit.dto.response.CourseResponseDto;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface CourseMapper {

    @Mapping(target = "courseId", ignore = true)
    @Mapping(target = "teacherId", ignore = true)
    @Mapping(target = "category", ignore = true)
    @Mapping(target = "slug", ignore = true)
    @Mapping(target = "status", ignore = true)
    @Mapping(target = "totalSections", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    @Mapping(target = "publishedAt", ignore = true)
    @Mapping(target = "sections", ignore = true)
    Course toEntity(CreateCourseRequestDto dto);

    @Mapping(source = "category.categoryId", target = "categoryId")
    @Mapping(source = "category.categoryName", target = "categoryName")
    CourseResponseDto toDto(Course course);
}
