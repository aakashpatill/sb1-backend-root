package io.skilled.skilledit.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(name = "PatchCategoryRequest",
        description = "Partial update: only the fields sent are changed. A field that is omitted or `null` keeps its current value.")
public record PatchCategoryRequestDto(
        @Schema(description = "New category name.", example = "Web Development")
        String categoryName,

        @Schema(description = "New description.", example = "Frontend and backend web technologies")
        String description,

        @Schema(description = "New position in the category list (1-based).", example = "2", minimum = "1")
        Integer displayOrder,

        @Schema(description = "Show (`true`) or hide (`false`) the category.", example = "true")
        Boolean active
) {
}
