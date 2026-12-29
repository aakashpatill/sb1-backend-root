package io.skilled.skilledit.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(name = "FieldError", description = "One field that failed validation.")
public record FieldErrorDto(
        @Schema(description = "Name of the invalid field in the request body.", example = "categoryName",
                requiredMode = Schema.RequiredMode.REQUIRED)
        String field,

        @Schema(description = "Why the value was rejected.", example = "Category name is required",
                requiredMode = Schema.RequiredMode.REQUIRED)
        String message
) {
}
