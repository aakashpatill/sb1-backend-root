package io.skilled.skilledit.controller;

import io.skilled.skilledit.controller.api.SectionApi;
import io.skilled.skilledit.dto.request.CreateSectionRequestDto;
import io.skilled.skilledit.security.AuthenticatedUser;
import io.skilled.skilledit.security.CurrentUser;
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
public class SectionController implements SectionApi {

    private final SectionService sectionService;

    @Override
    @PostMapping
    public ResponseEntity<SectionResponseDto> createSection(
            @PathVariable UUID courseId,
            @Valid @RequestBody CreateSectionRequestDto requestDto,
            @CurrentUser AuthenticatedUser user
            ) {
        SectionResponseDto response = sectionService.createSection(courseId, requestDto, user.userId());
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @Override
    @GetMapping
    public ResponseEntity<List<SectionResponseDto>> getSections(
            @PathVariable UUID courseId,
            @CurrentUser(required = false) AuthenticatedUser user
    ) {
        List<SectionResponseDto> response = sectionService.getSectionsByCourseId(courseId, user == null ? null : user.userId());
        return ResponseEntity.ok(response);
    }

    @Override
    @DeleteMapping("/{sectionId}")
    public ResponseEntity<Void> deleteSection(
            @PathVariable UUID courseId,
            @PathVariable UUID sectionId,
            @CurrentUser AuthenticatedUser user
    ) {
        sectionService.deleteSection(courseId, sectionId, user.userId());
        return ResponseEntity.noContent().build();
    }

}
