package io.skilled.skilledit.controller.api;

import io.skilled.skilledit.dto.request.CreateCategoryRequestDto;
import io.skilled.skilledit.dto.request.PatchCategoryRequestDto;
import io.skilled.skilledit.dto.response.CategoryListWrapperDto;
import io.skilled.skilledit.dto.response.CategoryResponseDto;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;

import java.util.UUID;

import static io.skilled.skilledit.openapi.OpenApiComponents.*;

/** OpenAPI documentation for {@code /api/v1/category}. Routing lives in CategoryController. */
@Tag(name = TAG_CATEGORIES)
public interface CategoryApi {

    @Operation(operationId = "listCategories", summary = "List categories",
            description = "Returns every category, active and inactive.")
    @ApiResponse(responseCode = "200", description = "All categories.")
    ResponseEntity<CategoryListWrapperDto> getCategories();

    @Operation(operationId = "getCategory", summary = "Get a category",
            description = "Returns one category by its ID, whether active or not.")
    @ApiResponse(responseCode = "200", description = "The category.")
    @ApiResponse(responseCode = "400", ref = REF_BAD_REQUEST)
    @ApiResponse(responseCode = "404", ref = REF_NOT_FOUND)
    ResponseEntity<CategoryResponseDto> getCategoryById(
            @Parameter(description = "Category ID.", example = "3fa85f64-5717-4562-b3fc-2c963f66afa6") UUID id);

    @Operation(operationId = "createCategory", summary = "Create a category",
            description = "Admins only. Creates a category at the end of the display order. Names are unique, ignoring case.")
    @SecurityRequirement(name = BEARER_AUTH)
    @ApiResponse(responseCode = "201", description = "Category created.")
    @ApiResponse(responseCode = "403", ref = REF_FORBIDDEN)
    @ApiResponse(responseCode = "400", ref = REF_VALIDATION_FAILED)
    @ApiResponse(responseCode = "409", ref = REF_CONFLICT)
    ResponseEntity<CategoryResponseDto> createCategory(
            @io.swagger.v3.oas.annotations.parameters.RequestBody(description = "The category to create.", required = true)
            CreateCategoryRequestDto requestDto);

    @Operation(operationId = "deleteCategory", summary = "Delete a category",
            description = "Admins only. Deletes the category and moves the categories after it up one place in the display order.")
    @SecurityRequirement(name = BEARER_AUTH)
    @ApiResponse(responseCode = "204", description = "Category deleted.")
    @ApiResponse(responseCode = "403", ref = REF_FORBIDDEN)
    @ApiResponse(responseCode = "400", ref = REF_BAD_REQUEST)
    @ApiResponse(responseCode = "404", ref = REF_NOT_FOUND)
    ResponseEntity<Void> deleteCategory(
            @Parameter(description = "Category ID.", example = "3fa85f64-5717-4562-b3fc-2c963f66afa6") UUID id);

    @Operation(operationId = "updateCategory", summary = "Update a category",
            description = "Admins only. Partial update: only fields present and non-null in the body change. "
                    + "Returns `409` if the update would change nothing.")
    @SecurityRequirement(name = BEARER_AUTH)
    @ApiResponse(responseCode = "200", description = "The updated category.")
    @ApiResponse(responseCode = "403", ref = REF_FORBIDDEN)
    @ApiResponse(responseCode = "400", ref = REF_VALIDATION_FAILED)
    @ApiResponse(responseCode = "404", ref = REF_NOT_FOUND)
    @ApiResponse(responseCode = "409", ref = REF_CONFLICT)
    ResponseEntity<CategoryResponseDto> patchCategory(
            @Parameter(description = "Category ID.", example = "3fa85f64-5717-4562-b3fc-2c963f66afa6") UUID id,
            @io.swagger.v3.oas.annotations.parameters.RequestBody(description = "The fields to change.", required = true)
            PatchCategoryRequestDto requestDto);
}
