package io.skilled.skilledit.controller;

import io.skilled.skilledit.access.CourseViewer;
import io.skilled.skilledit.controller.api.CourseApi;
import io.skilled.skilledit.dto.request.CreateCourseRequestDto;
import io.skilled.skilledit.dto.response.CourseContentDto;
import io.skilled.skilledit.dto.response.CourseResponseDto;
import io.skilled.skilledit.dto.response.UploadUrlResponse;
import io.skilled.skilledit.service.serviceinterface.CourseContentService;
import io.skilled.skilledit.service.serviceinterface.CourseService;
import io.skilled.skilledit.service.serviceinterface.StorageService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/courses")
public class CourseController implements CourseApi {

    private static final UUID DEFAULT_INSTRUCTOR_ID = UUID.fromString("00000000-0000-0000-0000-000000000001");

    private final CourseService courseService;
    private final StorageService storageService;
    private final CourseContentService courseContentService;

    public CourseController(CourseService courseService, StorageService storageService,
                            CourseContentService courseContentService){
        this.courseService = courseService;
        this.storageService = storageService;
        this.courseContentService = courseContentService;
    }

    @Override
    @PostMapping
    public ResponseEntity<CourseResponseDto> createCourse(
            @Valid @RequestBody CreateCourseRequestDto requestDto,
            @RequestHeader(name = "X-Instructor-Id", required = false) UUID instructorId
            ) {
        CourseResponseDto response = courseService.createCourse(requestDto, resolveInstructorId(instructorId));
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    /** DRAFT -> PUBLISHED. 409 with a violations list if the course content is not ready. */
    @Override
    @PostMapping("/{courseId}/publish")
    public ResponseEntity<CourseResponseDto> publishCourse(
            @PathVariable UUID courseId,
            @RequestHeader(name = "X-Instructor-Id", required = false) UUID instructorId
    ) {
        return ResponseEntity.ok(courseService.publishCourse(courseId, resolveInstructorId(instructorId)));
    }

    /** PUBLISHED -> DRAFT. */
    @Override
    @PostMapping("/{courseId}/unpublish")
    public ResponseEntity<CourseResponseDto> unpublishCourse(
            @PathVariable UUID courseId,
            @RequestHeader(name = "X-Instructor-Id", required = false) UUID instructorId
    ) {
        return ResponseEntity.ok(courseService.unpublishCourse(courseId, resolveInstructorId(instructorId)));
    }

    @Override
    @GetMapping("/{courseId}")
    public ResponseEntity<CourseResponseDto> getCourseById(@PathVariable UUID courseId){
        CourseResponseDto response = courseService.getCourseById(courseId);
        return ResponseEntity.ok(response);
    }

    /** The owning instructor sees the course exactly as an enrolled learner will, in any status. */
    @Override
    @GetMapping("/{courseId}/preview")
    public ResponseEntity<CourseContentDto> previewCourse(
            @PathVariable UUID courseId,
            @RequestHeader(name = "X-Instructor-Id", required = false) UUID instructorId
    ) {
        CourseViewer viewer = CourseViewer.instructor(resolveInstructorId(instructorId));
        return ResponseEntity.ok(courseContentService.getCourseContent(courseId, viewer));
    }

    /** An enrolled learner's view of a published course. */
    @Override
    @GetMapping("/{courseId}/content")
    public ResponseEntity<CourseContentDto> getCourseContent(
            @PathVariable UUID courseId,
            @RequestHeader(name = "X-Learner-Id") UUID learnerId
    ) {
        return ResponseEntity.ok(courseContentService.getCourseContent(courseId, CourseViewer.learner(learnerId)));
    }

    @Override
    @GetMapping("/upload-url")
    public ResponseEntity<UploadUrlResponse> getUploadUrl(
            @RequestParam @NotBlank(message = "filename is required") String fileName,
            @RequestParam @NotBlank(message = "contentType is required") String contentType
    ){
        
        UploadUrlResponse response = storageService.generateThumbnailUploadUrl(fileName, contentType);
        return ResponseEntity.ok(response);
    }

    // Temporary mocking for the pre-Security phase: fall back to a fixed instructor when no header is sent.
    private static UUID resolveInstructorId(UUID instructorId) {
        return instructorId != null ? instructorId : DEFAULT_INSTRUCTOR_ID;
    }
}
