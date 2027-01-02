package io.skilled.skilledit.controller.api;

import io.skilled.skilledit.dto.request.CreateSectionRequestDto;
import io.skilled.skilledit.dto.response.SectionResponseDto;
import io.skilled.skilledit.security.AuthenticatedUser;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;

import java.util.List;
import java.util.UUID;

import static io.skilled.skilledit.openapi.OpenApiComponents.*;

/** OpenAPI documentation for {@code /api/v1/courses/{courseId}/sections}. Routing lives in SectionController. */
@Tag(name = TAG_SECTIONS)
public interface SectionApi {

    @Operation(operationId = "createSection", summary = "Add a section to a course",
            description = "Adds a section at the end of the course. Only the owning instructor. "
                    + "Titles are unique within a course, ignoring case.")
    @SecurityRequirement(name = BEARER_AUTH)
    @ApiResponse(responseCode = "201", description = "Section created.")
    @ApiResponse(responseCode = "400", ref = REF_VALIDATION_FAILED)
    @ApiResponse(responseCode = "403", ref = REF_FORBIDDEN)
    @ApiResponse(responseCode = "404", ref = REF_NOT_FOUND)
    @ApiResponse(responseCode = "409", ref = REF_CONFLICT)
    ResponseEntity<SectionResponseDto> createSection(
            @Parameter(description = "Course ID.", example = "3fa85f64-5717-4562-b3fc-2c963f66afa6") UUID courseId,
            @io.swagger.v3.oas.annotations.parameters.RequestBody(description = "The section to create.", required = true)
            CreateSectionRequestDto requestDto,
            @Parameter(hidden = true) AuthenticatedUser user);

    @Operation(operationId = "listSections", summary = "List a course's sections",
            description = "Returns the course's sections in display order, each with its lessons. "
                    + "The owning instructor (with the bearer token) sees every course status, with `hlsPlaybackUrl` and "
                    + "`transcodeErrorMessage`; poll this to follow a video lesson's `videoStatus` while it is "
                    + "transcoded. Everyone else sees only `PUBLISHED` courses (otherwise `404`), without those two fields.")
    @ApiResponse(responseCode = "200", description = "The sections, in display order.")
    @ApiResponse(responseCode = "401", ref = REF_UNAUTHORIZED)
    @ApiResponse(responseCode = "400", ref = REF_BAD_REQUEST)
    @ApiResponse(responseCode = "404", ref = REF_NOT_FOUND)
    ResponseEntity<List<SectionResponseDto>> getSections(
            @Parameter(description = "Course ID.", example = "3fa85f64-5717-4562-b3fc-2c963f66afa6") UUID courseId,
            @Parameter(hidden = true) AuthenticatedUser user);

    @Operation(operationId = "deleteSection", summary = "Delete a section",
            description = "Deletes the section and its lessons. Only the owning instructor.")
    @SecurityRequirement(name = BEARER_AUTH)
    @ApiResponse(responseCode = "204", description = "Section deleted.")
    @ApiResponse(responseCode = "400", ref = REF_BAD_REQUEST)
    @ApiResponse(responseCode = "403", ref = REF_FORBIDDEN)
    @ApiResponse(responseCode = "404", ref = REF_NOT_FOUND)
    ResponseEntity<Void> deleteSection(
            @Parameter(description = "Course ID.", example = "3fa85f64-5717-4562-b3fc-2c963f66afa6") UUID courseId,
            @Parameter(description = "Section ID.", example = "9b2d7f1e-3c4a-4e5b-8f6a-1d2c3b4a5e6f") UUID sectionId,
            @Parameter(hidden = true) AuthenticatedUser user);
}
