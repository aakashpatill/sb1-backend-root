package io.skilled.skilledit.identity.web;

import io.skilled.skilledit.identity.domain.InstructorStatus;
import io.skilled.skilledit.identity.dto.InstructorApplicantResponse;
import io.skilled.skilledit.identity.dto.InstructorReviewRequest;
import io.skilled.skilledit.identity.dto.UserResponse;
import io.skilled.skilledit.identity.service.InstructorApprovalService;
import io.skilled.skilledit.identity.web.api.AdminApi;
import io.skilled.skilledit.security.AuthenticatedUser;
import io.skilled.skilledit.security.CurrentUser;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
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

/** Admin-only (enforced by the SecurityFilterChain for {@code /api/v1/admin/**}). */
@RestController
@RequestMapping("/api/v1/admin")
@RequiredArgsConstructor
public class AdminController implements AdminApi {

    private final InstructorApprovalService instructorApprovalService;

    @Override
    @GetMapping("/instructors")
    public ResponseEntity<List<InstructorApplicantResponse>> listInstructors(
            @RequestParam(defaultValue = "PENDING") InstructorStatus status) {
        return ResponseEntity.ok(instructorApprovalService.list(status));
    }

    @Override
    @PostMapping("/instructors/{userId}/approve")
    public ResponseEntity<UserResponse> approveInstructor(@PathVariable UUID userId, @CurrentUser AuthenticatedUser admin) {
        return ResponseEntity.ok(instructorApprovalService.approve(userId, admin.userId()));
    }

    @Override
    @PostMapping("/instructors/{userId}/reject")
    public ResponseEntity<UserResponse> rejectInstructor(@PathVariable UUID userId,
                                                         @Valid @RequestBody(required = false) InstructorReviewRequest request,
                                                         @CurrentUser AuthenticatedUser admin) {
        String reason = request == null ? null : request.reason();
        return ResponseEntity.ok(instructorApprovalService.reject(userId, admin.userId(), reason));
    }

    @Override
    @PostMapping("/users/{userId}/make-admin")
    public ResponseEntity<UserResponse> makeAdmin(@PathVariable UUID userId, @CurrentUser AuthenticatedUser admin) {
        return ResponseEntity.ok(instructorApprovalService.makeAdmin(userId, admin.userId()));
    }
}
