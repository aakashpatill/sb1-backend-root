package io.skilled.skilledit.service.serviceinterface;

import io.skilled.skilledit.dto.request.CreateSectionRequestDto;
import io.skilled.skilledit.dto.response.SectionResponseDto;

import org.jspecify.annotations.Nullable;

import java.util.List;
import java.util.UUID;

public interface SectionService {

    /** Adds a section at the end of the course. Only the owning instructor. */
    SectionResponseDto createSection(UUID courseId, CreateSectionRequestDto requestDto, UUID instructorId);

    /**
     * The course outline. The owner sees every status with playback URLs; everyone else
     * ({@code viewerId} null when anonymous) sees only PUBLISHED courses, without playback URLs.
     */
    List<SectionResponseDto> getSectionsByCourseId(UUID courseId, @Nullable UUID viewerId);

    /** Deletes a section of this course and its lessons. Only the owning instructor. */
    void deleteSection(UUID courseId, UUID sectionId, UUID instructorId);

}
