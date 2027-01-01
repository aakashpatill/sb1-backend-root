package io.skilled.skilledit.controller;

import io.skilled.skilledit.controller.api.SectionApi;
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

import static io.skilled.skilledit.controller.DevIdentityHeaders.resolveInstructorId;

@RestController
@RequestMapping("/api/v1/courses/{courseId}/sections")
@RequiredArgsConstructor
public class SectionController implements SectionApi {

    private final SectionService sectionService;

    @Override
    @PostMapping
    public ResponseEntity<SectionResponseDto> createSection(
            @PathVariable UUID courseId,
            @Valid @RequestBody CreateSectionRequestDto requestDto,
            @RequestHeader(name = "X-Instructor-Id", required = false) UUID instructorId
            ) {

        SectionResponseDto response = sectionService.createSection(courseId, requestDto, resolveInstructorId(instructorId));
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @Override
    @GetMapping
    public ResponseEntity<List<SectionResponseDto>> getSections(
            @PathVariable UUID courseId,
            @RequestHeader(name = "X-Instructor-Id", required = false) UUID instructorId
    ) {
        List<SectionResponseDto> response = sectionService.getSectionsByCourseId(courseId, instructorId);
        return ResponseEntity.ok(response);
    }

    @Override
    @DeleteMapping("/{sectionId}")
    public ResponseEntity<Void> deleteSection(
            @PathVariable UUID courseId,
            @PathVariable UUID sectionId,
            @RequestHeader(name = "X-Instructor-Id", required = false) UUID instructorId
    ) {

        sectionService.deleteSection(courseId, sectionId, resolveInstructorId(instructorId));
        return ResponseEntity.noContent().build();
    }

}
