package io.skilled.skilledit.identity.web.api;

import io.skilled.skilledit.identity.dto.UserResponse;
import io.skilled.skilledit.security.AuthenticatedUser;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;

import static io.skilled.skilledit.openapi.OpenApiComponents.*;

/** OpenAPI documentation for {@code /api/v1/users/me}. Routing lives in UserController. */
@Tag(name = TAG_USERS)
@SecurityRequirement(name = BEARER_AUTH)
public interface UserApi {

    @Operation(operationId = "requestInstructorAccess", summary = "Ask to become an instructor",
            description = "Moves the caller's `instructorStatus` from `NONE` or `REJECTED` to `PENDING`, for an admin to review.")
    @ApiResponse(responseCode = "200", description = "The updated user.")
    @ApiResponse(responseCode = "404", ref = REF_NOT_FOUND)
    @ApiResponse(responseCode = "409", ref = REF_CONFLICT)
    ResponseEntity<UserResponse> requestInstructor(@Parameter(hidden = true) AuthenticatedUser user);
}
