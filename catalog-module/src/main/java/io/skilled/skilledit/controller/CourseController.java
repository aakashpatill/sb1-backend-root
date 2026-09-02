package io.skilled.skilledit.controller;

import io.skilled.skilledit.dto.request.CreateCourseRequestDto;
import io.skilled.skilledit.dto.response.CourseResponseDto;
import io.skilled.skilledit.service.serviceinterface.CourseService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/courses")
public class CourseController {

    private final CourseService courseService;

    public CourseController(CourseService courseService){
        this.courseService = courseService;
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
}
