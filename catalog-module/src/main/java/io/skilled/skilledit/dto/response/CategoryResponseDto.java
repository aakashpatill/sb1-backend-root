package io.skilled.skilledit.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(name = "Category", description = "A course category.")
public record CategoryResponseDto(
        @Schema(description = "Category ID.", format = "uuid", example = "3fa85f64-5717-4562-b3fc-2c963f66afa6",
                accessMode = Schema.AccessMode.READ_ONLY, requiredMode = Schema.RequiredMode.REQUIRED)
        String categoryId,

        @Schema(description = "Category name.", example = "Web Development", requiredMode = Schema.RequiredMode.REQUIRED)
        String categoryName,

        @Schema(description = "What the category covers.", example = "Frontend and backend web technologies")
        String description,

        @Schema(description = "Position in the category list (1-based).", example = "1", requiredMode = Schema.RequiredMode.REQUIRED)
        Integer displayOrder,

        @Schema(description = "Whether the category is visible.", example = "true", requiredMode = Schema.RequiredMode.REQUIRED)
        Boolean active
) {
}
