package io.skilled.skilledit.controller;

import io.skilled.skilledit.dto.request.CreateCourseRequestDto;
import io.skilled.skilledit.dto.response.CourseResponseDto;
import io.skilled.skilledit.dto.response.UploadUrlResponse;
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
public class CourseController {

    private final CourseService courseService;
    private final StorageService storageService;

    public CourseController(CourseService courseService, StorageService storageService){
        this.courseService = courseService;
        this.storageService = storageService;
    }

    @PostMapping
    public ResponseEntity<CourseResponseDto> createCourse(
            @Valid @RequestBody CreateCourseRequestDto requestDto,
            @RequestHeader(name = "X-Teacher-Id", required = false) UUID teacherId
            ) {
        // Temporary Mocking for pre-Security phase

        UUID activeTeacherId = (teacherId != null) ? teacherId : UUID.fromString("00000000-0000-0000-0000-000000000001");

        CourseResponseDto response = courseService.createCourse(requestDto, activeTeacherId);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping("/{courseId}")
    public ResponseEntity<CourseResponseDto> getCourseById(@PathVariable UUID courseId){
        CourseResponseDto response = courseService.getCourseById(courseId);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/upload-url")
    public ResponseEntity<UploadUrlResponse> getUploadUrl(
            @RequestParam @NotBlank(message = "filename is required") String fileName,
            @RequestParam @NotBlank(message = "contentType is required") String contentType
    ){
        
        UploadUrlResponse response = storageService.generateThumbnailUploadUrl(fileName, contentType);
        return ResponseEntity.ok(response);
    }
}
