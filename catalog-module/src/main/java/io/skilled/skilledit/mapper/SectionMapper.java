package io.skilled.skilledit.mapper;

import io.skilled.skilledit.domain.Lesson;
import io.skilled.skilledit.domain.Section;
import io.skilled.skilledit.dto.request.CreateSectionRequestDto;
import io.skilled.skilledit.dto.response.LessonSummaryDto;
import io.skilled.skilledit.dto.response.SectionResponseDto;
import io.skilled.skilledit.internal.LessonType;
import io.skilled.skilledit.internal.VideoStatus;
import io.skilled.skilledit.service.serviceinterface.HlsPlaybackService;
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

    @Mapping(target = "hlsPlaybackUrl", expression = "java(hlsPlaybackUrl(lesson))")
    LessonSummaryDto toLessonDto(Lesson lesson);

    /** Preview playlist URL, only for video lessons that finished transcoding. */
    default String hlsPlaybackUrl(Lesson lesson) {
        if (lesson.getLessonType() != LessonType.VIDEO
                || lesson.getVideoStatus() != VideoStatus.READY
                || lesson.getHlsManifestUrl() == null
                || lesson.getHlsManifestUrl().isBlank()) {
            return null;
        }
        return HlsPlaybackService.playbackPath(lesson.getLessonId());
    }
}
