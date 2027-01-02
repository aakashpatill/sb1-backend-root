package io.skilled.skilledit.mapper;

import io.skilled.skilledit.domain.Lesson;
import io.skilled.skilledit.domain.Section;
import io.skilled.skilledit.dto.request.CreateSectionRequestDto;
import io.skilled.skilledit.dto.response.LessonSummaryDto;
import io.skilled.skilledit.dto.response.SectionResponseDto;
import io.skilled.skilledit.service.serviceinterface.HlsPlaybackService;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.Named;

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

    /** Public outline: same as {@link #toDto}, without playback URLs or transcode errors. */
    @Named("publicSection")
    @Mapping(source = "course.courseId", target = "courseId")
    @Mapping(target = "lessons", qualifiedByName = "publicLessons")
    SectionResponseDto toPublicDto(Section section);

    @Named("publicSections")
    default List<SectionResponseDto> toPublicDtoList(List<Section> sections) {
        return sections.stream().map(this::toPublicDto).toList();
    }

    @Named("publicLessons")
    default List<LessonSummaryDto> toPublicLessonDtoList(List<Lesson> lessons) {
        return lessons == null ? null : lessons.stream().map(this::toPublicLessonDto).toList();
    }

    @Named("publicLesson")
    @Mapping(target = "hlsPlaybackUrl", ignore = true)
    @Mapping(target = "transcodeErrorMessage", ignore = true)
    LessonSummaryDto toPublicLessonDto(Lesson lesson);

    @Mapping(target = "hlsPlaybackUrl", expression = "java(hlsPlaybackUrl(lesson))")
    LessonSummaryDto toLessonDto(Lesson lesson);

    /** Playlist URL, only for video lessons that finished transcoding. */
    default String hlsPlaybackUrl(Lesson lesson) {
        return HlsPlaybackService.playbackPathIfPlayable(lesson);
    }
}
