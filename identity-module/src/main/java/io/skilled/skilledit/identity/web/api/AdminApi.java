package io.skilled.skilledit.identity.web.api;

import io.skilled.skilledit.identity.domain.AccountStatus;
import io.skilled.skilledit.identity.domain.InstructorStatus;
import io.skilled.skilledit.identity.dto.AdminUserResponse;
import io.skilled.skilledit.identity.dto.InstructorApplicantResponse;
import io.skilled.skilledit.identity.dto.InstructorReviewRequest;
import io.skilled.skilledit.identity.dto.PageResponse;
import io.skilled.skilledit.identity.dto.UserResponse;
import io.skilled.skilledit.security.AuthenticatedUser;
import io.skilled.skilledit.security.PlatformRole;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;

import java.util.List;
import java.util.UUID;

import static io.skilled.skilledit.openapi.OpenApiComponents.*;

/** OpenAPI documentation for {@code /api/v1/admin}. Routing lives in AdminController. */
@Tag(name = TAG_ADMIN)
@SecurityRequirement(name = BEARER_AUTH)
public interface AdminApi {

    @Operation(operationId = "listInstructorApplicants", summary = "List users by instructor status",
            description = "Admins only. Lists users with the given `instructorStatus` (default `PENDING`), oldest account first.")
    @ApiResponse(responseCode = "200", description = "Matching users.")
    @ApiResponse(responseCode = "400", ref = REF_BAD_REQUEST)
    @ApiResponse(responseCode = "403", ref = REF_FORBIDDEN)
    ResponseEntity<List<InstructorApplicantResponse>> listInstructors(
            @Parameter(description = "Instructor status to list.", example = "PENDING") InstructorStatus status);

    @Operation(operationId = "approveInstructor", summary = "Approve an instructor",
            description = "Admins only. Grants the `INSTRUCTOR` role; the user sees it after their next `refreshSession`.")
    @ApiResponse(responseCode = "200", description = "The updated user.")
    @ApiResponse(responseCode = "400", ref = REF_BAD_REQUEST)
    @ApiResponse(responseCode = "403", ref = REF_FORBIDDEN)
    @ApiResponse(responseCode = "404", ref = REF_NOT_FOUND)
    @ApiResponse(responseCode = "409", ref = REF_CONFLICT)
    ResponseEntity<UserResponse> approveInstructor(
            @Parameter(description = "User ID.", example = "5f0c2a4e-1b2c-4d3e-8f90-a1b2c3d4e5f6") UUID userId,
            @Parameter(hidden = true) AuthenticatedUser admin);

    @Operation(operationId = "rejectInstructor", summary = "Reject an instructor",
            description = "Admins only. Turns down a `PENDING` request, or takes the `INSTRUCTOR` role from an approved "
                    + "instructor. Admins cannot be rejected. The user may ask again later.")
    @ApiResponse(responseCode = "200", description = "The updated user.")
    @ApiResponse(responseCode = "400", ref = REF_VALIDATION_FAILED)
    @ApiResponse(responseCode = "403", ref = REF_FORBIDDEN)
    @ApiResponse(responseCode = "404", ref = REF_NOT_FOUND)
    @ApiResponse(responseCode = "409", ref = REF_CONFLICT)
    ResponseEntity<UserResponse> rejectInstructor(
            @Parameter(description = "User ID.", example = "5f0c2a4e-1b2c-4d3e-8f90-a1b2c3d4e5f6") UUID userId,
            @io.swagger.v3.oas.annotations.parameters.RequestBody(description = "Optional reason.")
            InstructorReviewRequest request,
            @Parameter(hidden = true) AuthenticatedUser admin);

    @Operation(operationId = "makeAdmin", summary = "Make a user an admin",
            description = "Admins only. Grants `LEARNER`, `INSTRUCTOR` and `ADMIN` and approves them as instructor.")
    @ApiResponse(responseCode = "200", description = "The updated user.")
    @ApiResponse(responseCode = "400", ref = REF_BAD_REQUEST)
    @ApiResponse(responseCode = "403", ref = REF_FORBIDDEN)
    @ApiResponse(responseCode = "404", ref = REF_NOT_FOUND)
    ResponseEntity<UserResponse> makeAdmin(
            @Parameter(description = "User ID.", example = "5f0c2a4e-1b2c-4d3e-8f90-a1b2c3d4e5f6") UUID userId,
            @Parameter(hidden = true) AuthenticatedUser admin);

    @Operation(operationId = "searchUsers", summary = "Search users",
            description = "Admins only. Newest accounts first. `q` matches email or name (case ignored); the other "
                    + "filters are exact. `size` is capped at 100.")
    @ApiResponse(responseCode = "200", description = "One page of users.")
    @ApiResponse(responseCode = "400", ref = REF_BAD_REQUEST)
    @ApiResponse(responseCode = "403", ref = REF_FORBIDDEN)
    ResponseEntity<PageResponse<AdminUserResponse>> searchUsers(
            @Parameter(description = "Text in the email or name.", example = "ada") String q,
            @Parameter(description = "Only users holding this role.", example = "INSTRUCTOR") PlatformRole role,
            @Parameter(description = "Only users with this account status.", example = "ACTIVE") AccountStatus status,
            @Parameter(description = "Only users with this instructor status.", example = "PENDING") InstructorStatus instructorStatus,
            @Parameter(description = "Zero-based page.", example = "0") int page,
            @Parameter(description = "Page size (1-100).", example = "20") int size);

    @Operation(operationId = "lookupUsers", summary = "Get users by ID",
            description = "Admins only. At most 100 IDs; unknown IDs are left out. Used to show names next to IDs "
                    + "(for example in the enrollment queue).")
    @ApiResponse(responseCode = "200", description = "The users found.")
    @ApiResponse(responseCode = "400", ref = REF_BAD_REQUEST)
    @ApiResponse(responseCode = "403", ref = REF_FORBIDDEN)
    ResponseEntity<List<AdminUserResponse>> lookupUsers(
            @Parameter(description = "User IDs, comma-separated.") List<UUID> ids);

    @Operation(operationId = "suspendUser", summary = "Suspend a user",
            description = "Admins only. The user can no longer sign in or refresh, and every session is ended. An access "
                    + "token already issued keeps working until it expires (15 minutes by default). Admins, and you "
                    + "yourself, cannot be suspended.")
    @ApiResponse(responseCode = "200", description = "The updated user.")
    @ApiResponse(responseCode = "400", ref = REF_BAD_REQUEST)
    @ApiResponse(responseCode = "403", ref = REF_FORBIDDEN)
    @ApiResponse(responseCode = "404", ref = REF_NOT_FOUND)
    @ApiResponse(responseCode = "409", ref = REF_CONFLICT)
    ResponseEntity<AdminUserResponse> suspendUser(
            @Parameter(description = "User ID.", example = "5f0c2a4e-1b2c-4d3e-8f90-a1b2c3d4e5f6") UUID userId,
            @Parameter(hidden = true) AuthenticatedUser admin);

    @Operation(operationId = "reactivateUser", summary = "Reactivate a user",
            description = "Admins only. A suspended user may sign in again.")
    @ApiResponse(responseCode = "200", description = "The updated user.")
    @ApiResponse(responseCode = "400", ref = REF_BAD_REQUEST)
    @ApiResponse(responseCode = "403", ref = REF_FORBIDDEN)
    @ApiResponse(responseCode = "404", ref = REF_NOT_FOUND)
    @ApiResponse(responseCode = "409", ref = REF_CONFLICT)
    ResponseEntity<AdminUserResponse> reactivateUser(
            @Parameter(description = "User ID.", example = "5f0c2a4e-1b2c-4d3e-8f90-a1b2c3d4e5f6") UUID userId,
            @Parameter(hidden = true) AuthenticatedUser admin);
}
