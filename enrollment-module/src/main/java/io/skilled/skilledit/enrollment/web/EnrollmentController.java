package io.skilled.skilledit.enrollment.web;

import io.skilled.skilledit.enrollment.domain.EnrollmentStatus;
import io.skilled.skilledit.enrollment.dto.EnrollmentResponse;
import io.skilled.skilledit.enrollment.dto.EnrollmentReviewRequest;
import io.skilled.skilledit.enrollment.service.EnrollmentService;
import io.skilled.skilledit.enrollment.web.api.EnrollmentApi;
import io.skilled.skilledit.security.AuthenticatedUser;
import io.skilled.skilledit.security.CurrentUser;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class EnrollmentController implements EnrollmentApi {

    private final EnrollmentService enrollmentService;

    @Override
    @PostMapping("/courses/{courseId}/enrollments")
    public ResponseEntity<EnrollmentResponse> requestEnrollment(@PathVariable UUID courseId,
                                                                @CurrentUser AuthenticatedUser user) {
        return ResponseEntity.status(HttpStatus.CREATED).body(enrollmentService.request(courseId, user));
    }

    @Override
    @GetMapping("/enrollments/me")
    public ResponseEntity<List<EnrollmentResponse>> listMyEnrollments(@CurrentUser AuthenticatedUser user) {
        return ResponseEntity.ok(enrollmentService.mine(user.userId()));
    }

    @Override
    @GetMapping("/enrollments")
    public ResponseEntity<List<EnrollmentResponse>> listEnrollments(
            @RequestParam(required = false) EnrollmentStatus status,
            @RequestParam(required = false) UUID courseId,
            @RequestParam(required = false) UUID learnerId,
            @CurrentUser AuthenticatedUser user) {
        return ResponseEntity.ok(enrollmentService.list(user, status, courseId, learnerId));
    }

    @Override
    @PostMapping("/enrollments/{enrollmentId}/approve")
    public ResponseEntity<EnrollmentResponse> approveEnrollment(@PathVariable UUID enrollmentId,
                                                                @CurrentUser AuthenticatedUser user) {
        return ResponseEntity.ok(enrollmentService.approve(enrollmentId, user));
    }

    @Override
    @PostMapping("/enrollments/{enrollmentId}/reject")
    public ResponseEntity<EnrollmentResponse> rejectEnrollment(
            @PathVariable UUID enrollmentId,
            @Valid @RequestBody(required = false) EnrollmentReviewRequest request,
            @CurrentUser AuthenticatedUser user) {
        return ResponseEntity.ok(enrollmentService.reject(enrollmentId, user, request == null ? null : request.reason()));
    }

    @Override
    @PostMapping("/enrollments/{enrollmentId}/revoke")
    public ResponseEntity<EnrollmentResponse> revokeEnrollment(
            @PathVariable UUID enrollmentId,
            @Valid @RequestBody(required = false) EnrollmentReviewRequest request,
            @CurrentUser AuthenticatedUser user) {
        return ResponseEntity.ok(enrollmentService.revoke(enrollmentId, user, request == null ? null : request.reason()));
    }
}
