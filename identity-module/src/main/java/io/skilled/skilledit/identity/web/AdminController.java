package io.skilled.skilledit.identity.web;

import io.skilled.skilledit.identity.domain.AccountStatus;
import io.skilled.skilledit.identity.domain.InstructorStatus;
import io.skilled.skilledit.identity.dto.AdminUserResponse;
import io.skilled.skilledit.identity.dto.InstructorApplicantResponse;
import io.skilled.skilledit.identity.dto.InstructorReviewRequest;
import io.skilled.skilledit.identity.dto.PageResponse;
import io.skilled.skilledit.identity.dto.UserResponse;
import io.skilled.skilledit.identity.service.AdminUserService;
import io.skilled.skilledit.identity.service.InstructorApprovalService;
import io.skilled.skilledit.identity.web.api.AdminApi;
import io.skilled.skilledit.security.AuthenticatedUser;
import io.skilled.skilledit.security.CurrentUser;
import io.skilled.skilledit.security.PlatformRole;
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
    private final AdminUserService adminUserService;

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

    @Override
    @GetMapping("/users")
    public ResponseEntity<PageResponse<AdminUserResponse>> searchUsers(
            @RequestParam(required = false) String q,
            @RequestParam(required = false) PlatformRole role,
            @RequestParam(required = false) AccountStatus status,
            @RequestParam(required = false) InstructorStatus instructorStatus,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(adminUserService.search(q, role, status, instructorStatus, page, size));
    }

    @Override
    @GetMapping("/users/lookup")
    public ResponseEntity<List<AdminUserResponse>> lookupUsers(@RequestParam List<UUID> ids) {
        return ResponseEntity.ok(adminUserService.lookup(ids));
    }

    @Override
    @PostMapping("/users/{userId}/suspend")
    public ResponseEntity<AdminUserResponse> suspendUser(@PathVariable UUID userId, @CurrentUser AuthenticatedUser admin) {
        return ResponseEntity.ok(adminUserService.suspend(userId, admin.userId()));
    }

    @Override
    @PostMapping("/users/{userId}/reactivate")
    public ResponseEntity<AdminUserResponse> reactivateUser(@PathVariable UUID userId, @CurrentUser AuthenticatedUser admin) {
        return ResponseEntity.ok(adminUserService.reactivate(userId, admin.userId()));
    }
}
