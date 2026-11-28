package io.skilled.skilledit.service.serviceinterface;

import io.skilled.skilledit.dto.request.CreateSectionRequestDto;
import io.skilled.skilledit.dto.response.SectionResponseDto;

import java.util.List;
import java.util.UUID;

public interface SectionService {

    SectionResponseDto createSection(UUID courseId, CreateSectionRequestDto requestDto);
    List<SectionResponseDto> getSectionsByCourseId(UUID courseId);
    void deleteSection(UUID courseId, UUID sectionId);

}
