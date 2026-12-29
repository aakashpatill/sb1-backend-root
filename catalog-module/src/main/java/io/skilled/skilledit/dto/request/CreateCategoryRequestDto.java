package io.skilled.skilledit.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;

@Schema(name = "CreateCategoryRequest", description = "A new course category. It is added at the end of the display order.")
public record CreateCategoryRequestDto(
        @Schema(description = "Category name, unique (case-insensitive).", example = "Web Development",
                requiredMode = Schema.RequiredMode.REQUIRED)
        @NotBlank(message = "Category name is required")
        String categoryName,

        @Schema(description = "What the category covers.", example = "Frontend and backend web technologies")
        String description,

        @Schema(description = "Whether the category is visible. Defaults to `true` when omitted.",
                example = "true", defaultValue = "true")
        Boolean active
) {
}
