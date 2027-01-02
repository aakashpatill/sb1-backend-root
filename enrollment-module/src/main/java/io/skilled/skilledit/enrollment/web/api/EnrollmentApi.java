package io.skilled.skilledit.enrollment.web.api;

import io.skilled.skilledit.enrollment.domain.EnrollmentStatus;
import io.skilled.skilledit.enrollment.dto.EnrollmentResponse;
import io.skilled.skilledit.enrollment.dto.EnrollmentReviewRequest;
import io.skilled.skilledit.security.AuthenticatedUser;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;

import java.util.List;
import java.util.UUID;

import static io.skilled.skilledit.openapi.OpenApiComponents.BEARER_AUTH;
import static io.skilled.skilledit.openapi.OpenApiComponents.REF_BAD_REQUEST;
import static io.skilled.skilledit.openapi.OpenApiComponents.REF_CONFLICT;
import static io.skilled.skilledit.openapi.OpenApiComponents.REF_FORBIDDEN;
import static io.skilled.skilledit.openapi.OpenApiComponents.REF_NOT_FOUND;
import static io.skilled.skilledit.openapi.OpenApiComponents.REF_VALIDATION_FAILED;
import static io.skilled.skilledit.openapi.OpenApiComponents.TAG_ENROLLMENTS;

@Tag(name = TAG_ENROLLMENTS)
@SecurityRequirement(name = BEARER_AUTH)
public interface EnrollmentApi {

    String COURSE_ID_EXAMPLE = "3fa85f64-5717-4562-b3fc-2c963f66afa6";
    String ENROLLMENT_ID_EXAMPLE = "7c9e6679-7425-40de-944b-e07fc1f90ae7";

    @Operation(operationId = "requestEnrollment", summary = "Ask to join a course",
            description = """
                    Creates a `PENDING` enrollment for the caller in a `PUBLISHED` course. An admin reviews it
                    (or, when `skilledit.enrollment.allow-instructor-approval` is on, the course's instructor).
                    Any signed-in user may enroll, instructors included, except in their own course.
                    After a rejection or revocation the same request starts a new review.""")
    @ApiResponse(responseCode = "201", description = "Enrollment requested.")
    @ApiResponse(responseCode = "400", ref = REF_BAD_REQUEST)
    @ApiResponse(responseCode = "404", ref = REF_NOT_FOUND)
    @ApiResponse(responseCode = "409", ref = REF_CONFLICT)
    ResponseEntity<EnrollmentResponse> requestEnrollment(
            @Parameter(description = "Course ID.", example = COURSE_ID_EXAMPLE) UUID courseId,
            @Parameter(hidden = true) AuthenticatedUser user);

    @Operation(operationId = "listMyEnrollments", summary = "List my enrollments",
            description = "The caller's enrollments in every status, newest request first.")
    @ApiResponse(responseCode = "200", description = "The caller's enrollments.")
    ResponseEntity<List<EnrollmentResponse>> listMyEnrollments(@Parameter(hidden = true) AuthenticatedUser user);

    @Operation(operationId = "listEnrollments", summary = "List enrollments to review",
            description = """
                    The review queue, oldest request first. Admins see every course. Instructors see their own
                    courses only when `skilledit.enrollment.allow-instructor-approval` is on; otherwise `403`.""")
    @ApiResponse(responseCode = "200", description = "Matching enrollments.")
    @ApiResponse(responseCode = "400", ref = REF_BAD_REQUEST)
    @ApiResponse(responseCode = "403", ref = REF_FORBIDDEN)
    ResponseEntity<List<EnrollmentResponse>> listEnrollments(
            @Parameter(description = "Only enrollments in this status.", example = "PENDING") EnrollmentStatus status,
            @Parameter(description = "Only enrollments in this course.", example = COURSE_ID_EXAMPLE) UUID courseId,
            @Parameter(description = "Only enrollments of this learner.", example = "9b2f4d1a-6c3e-4f7a-8d5b-2e1c0a9f8b7d")
            UUID learnerId,
            @Parameter(hidden = true) AuthenticatedUser user);

    @Operation(operationId = "approveEnrollment", summary = "Approve an enrollment",
            description = """
                    Moves a `PENDING` enrollment to `APPROVED`: the learner can now open the course content
                    and play its videos. An enrollment the caller may not review is reported as `404`.""")
    @ApiResponse(responseCode = "200", description = "The approved enrollment.")
    @ApiResponse(responseCode = "400", ref = REF_BAD_REQUEST)
    @ApiResponse(responseCode = "403", ref = REF_FORBIDDEN)
    @ApiResponse(responseCode = "404", ref = REF_NOT_FOUND)
    @ApiResponse(responseCode = "409", ref = REF_CONFLICT)
    ResponseEntity<EnrollmentResponse> approveEnrollment(
            @Parameter(description = "Enrollment ID.", example = ENROLLMENT_ID_EXAMPLE) UUID enrollmentId,
            @Parameter(hidden = true) AuthenticatedUser user);

    @Operation(operationId = "rejectEnrollment", summary = "Reject an enrollment",
            description = """
                    Moves a `PENDING` enrollment to `REJECTED`, with an optional reason for the learner, who
                    may ask again later. An enrollment the caller may not review is reported as `404`.""")
    @ApiResponse(responseCode = "200", description = "The rejected enrollment.")
    @ApiResponse(responseCode = "400", ref = REF_VALIDATION_FAILED)
    @ApiResponse(responseCode = "403", ref = REF_FORBIDDEN)
    @ApiResponse(responseCode = "404", ref = REF_NOT_FOUND)
    @ApiResponse(responseCode = "409", ref = REF_CONFLICT)
    ResponseEntity<EnrollmentResponse> rejectEnrollment(
            @Parameter(description = "Enrollment ID.", example = ENROLLMENT_ID_EXAMPLE) UUID enrollmentId,
            EnrollmentReviewRequest request,
            @Parameter(hidden = true) AuthenticatedUser user);

    @Operation(operationId = "revokeEnrollment", summary = "Revoke an enrollment",
            description = """
                    Admins only. Moves an `APPROVED` enrollment to `REVOKED`: the learner can no longer open the
                    course content or play its videos. The learner may ask again.""")
    @ApiResponse(responseCode = "200", description = "The revoked enrollment.")
    @ApiResponse(responseCode = "400", ref = REF_VALIDATION_FAILED)
    @ApiResponse(responseCode = "403", ref = REF_FORBIDDEN)
    @ApiResponse(responseCode = "404", ref = REF_NOT_FOUND)
    @ApiResponse(responseCode = "409", ref = REF_CONFLICT)
    ResponseEntity<EnrollmentResponse> revokeEnrollment(
            @Parameter(description = "Enrollment ID.", example = ENROLLMENT_ID_EXAMPLE) UUID enrollmentId,
            @io.swagger.v3.oas.annotations.parameters.RequestBody(description = "Optional reason.")
            EnrollmentReviewRequest request,
            @Parameter(hidden = true) AuthenticatedUser user);
}
