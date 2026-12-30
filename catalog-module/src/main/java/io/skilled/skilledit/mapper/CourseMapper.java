package io.skilled.skilledit.mapper;

import io.skilled.skilledit.domain.Course;
import io.skilled.skilledit.dto.request.CreateCourseRequestDto;
import io.skilled.skilledit.dto.response.CourseResponseDto;
import io.skilled.skilledit.service.serviceimplementation.StorageServiceImpl;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingConstants;
import org.springframework.beans.factory.annotation.Autowired;

@Mapper(componentModel = MappingConstants.ComponentModel.SPRING)
public abstract class CourseMapper {

    @Autowired
    protected StorageServiceImpl storageService;

    @Mapping(target = "courseId", ignore = true)
    @Mapping(target = "instructorId", ignore = true)
    @Mapping(target = "category", ignore = true)
    @Mapping(target = "slug", ignore = true)
    @Mapping(target = "status", ignore = true)
    @Mapping(target = "totalSections", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    @Mapping(target = "publishedAt", ignore = true)
    @Mapping(target = "sections", ignore = true)
    public abstract Course toEntity(CreateCourseRequestDto dto);

    @Mapping(source = "category.categoryId", target = "categoryId")
    @Mapping(source = "category.categoryName", target = "categoryName")
    @Mapping(
            target = "thumbnailUrl",
            expression = "java(storageService.generateThumbnailReadUrl(course.getThumbnailUrl()))"
    )
    public abstract CourseResponseDto toDto(Course course);
}
