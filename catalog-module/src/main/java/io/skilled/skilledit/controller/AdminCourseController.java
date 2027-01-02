package io.skilled.skilledit.controller;

import io.skilled.skilledit.controller.api.AdminCourseApi;
import io.skilled.skilledit.dto.response.AdminCoursePage;
import io.skilled.skilledit.dto.response.CourseResponseDto;
import io.skilled.skilledit.internal.CourseStatus;
import io.skilled.skilledit.security.AuthenticatedUser;
import io.skilled.skilledit.security.CurrentUser;
import io.skilled.skilledit.service.serviceimplementation.AdminCourseService;
import io.skilled.skilledit.service.serviceinterface.CourseService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

/** Admin-only (enforced by the SecurityFilterChain for {@code /api/v1/admin/**}). */
@RestController
@RequestMapping("/api/v1/admin/courses")
@RequiredArgsConstructor
public class AdminCourseController implements AdminCourseApi {

    private final AdminCourseService adminCourseService;
    private final CourseService courseService;

    @Override
    @GetMapping
    public ResponseEntity<AdminCoursePage> searchCourses(
            @RequestParam(required = false) String q,
            @RequestParam(required = false) CourseStatus status,
            @RequestParam(required = false) UUID instructorId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(adminCourseService.search(q, status, instructorId, page, size));
    }

    @Override
    @PostMapping("/{courseId}/unpublish")
    public ResponseEntity<CourseResponseDto> unpublishCourse(@PathVariable UUID courseId,
                                                             @CurrentUser AuthenticatedUser admin) {
        return ResponseEntity.ok(courseService.adminUnpublishCourse(courseId, admin.userId()));
    }
}
