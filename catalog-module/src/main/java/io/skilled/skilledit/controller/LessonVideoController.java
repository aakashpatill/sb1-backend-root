package io.skilled.skilledit.controller;

import io.skilled.skilledit.controller.api.LessonVideoApi;
import io.skilled.skilledit.dto.request.CreateVideoLessonRequestDto;
import io.skilled.skilledit.dto.request.VideoUploadUrlRequestDto;
import io.skilled.skilledit.dto.response.VideoLessonResponse;
import io.skilled.skilledit.dto.response.VideoUploadUrlResponse;
import io.skilled.skilledit.service.serviceinterface.LessonVideoService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

import static io.skilled.skilledit.controller.DevIdentityHeaders.resolveInstructorId;

@RestController
@RequestMapping("/api/v1/sections/{sectionId}/lessons/video")
@RequiredArgsConstructor
public class LessonVideoController implements LessonVideoApi {

    private final LessonVideoService lessonVideoService;

    /** Step 1: get a signed upload URL. No lesson is created yet. */
    @Override
    @PostMapping("/upload-url")
    public ResponseEntity<VideoUploadUrlResponse> createUploadUrl(
            @PathVariable UUID sectionId, @Valid @RequestBody VideoUploadUrlRequestDto dto,
            @RequestHeader(name = "X-Instructor-Id", required = false) UUID instructorId) {
        return ResponseEntity.ok(lessonVideoService.requestUploadUrl(sectionId, dto, resolveInstructorId(instructorId)));
    }

    /** Step 4: after the upload finished, verify the file and create the lesson. */
    @Override
    @PostMapping
    public ResponseEntity<VideoLessonResponse> createVideoLesson(
            @PathVariable UUID sectionId, @Valid @RequestBody CreateVideoLessonRequestDto dto,
            @RequestHeader(name = "X-Instructor-Id", required = false) UUID instructorId) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(lessonVideoService.createVideoLesson(sectionId, dto, resolveInstructorId(instructorId)));
    }
}
