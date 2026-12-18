package io.skilled.skilledit.mapper;

import io.skilled.skilledit.domain.Lesson;
import io.skilled.skilledit.domain.Section;
import io.skilled.skilledit.dto.request.CreateSectionRequestDto;
import io.skilled.skilledit.dto.response.LessonSummaryDto;
import io.skilled.skilledit.dto.response.SectionResponseDto;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import java.util.List;

@Mapper(componentModel = "spring")
public interface SectionMapper {

    @Mapping(target = "sectionId", ignore = true)
    @Mapping(target = "course", ignore = true)
    @Mapping(target = "displayOrder", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    @Mapping(target = "lessons", ignore = true)
    Section toEntity(CreateSectionRequestDto dto);

    @Mapping(source = "course.courseId", target = "courseId")
    SectionResponseDto toDto(Section section);

    List<SectionResponseDto> toDtoList(List<Section> sections);

    LessonSummaryDto toLessonDto(Lesson lesson);
}
