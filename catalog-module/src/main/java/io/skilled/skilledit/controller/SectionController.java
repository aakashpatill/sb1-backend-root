package io.skilled.skilledit.controller;

import io.skilled.skilledit.dto.request.CreateCategoryRequestDto;
import io.skilled.skilledit.dto.request.CreateSectionRequestDto;
import io.skilled.skilledit.dto.response.SectionResponseDto;
import io.skilled.skilledit.service.serviceinterface.SectionService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/courses/{courseId}/sections")
@RequiredArgsConstructor
public class SectionController {

    private final SectionService sectionService;

    @PostMapping
    public ResponseEntity<SectionResponseDto> createSection(
            @PathVariable UUID courseId,
            @Valid @RequestBody CreateSectionRequestDto requestDto
            ) {

        SectionResponseDto response = sectionService.createSection(courseId, requestDto);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping
    public ResponseEntity<List<SectionResponseDto>> getSections(@PathVariable UUID courseId) {
        List<SectionResponseDto> response = sectionService.getSectionsByCourseId(courseId);
        return ResponseEntity.ok(response);
    }

    @DeleteMapping("/{sectionId}")
    public ResponseEntity<Void> deleteSection(
            @PathVariable UUID courseId,
            @PathVariable UUID sectionId
    ) {

        sectionService.deleteSection(courseId, sectionId);
        return ResponseEntity.noContent().build();
    }

}
