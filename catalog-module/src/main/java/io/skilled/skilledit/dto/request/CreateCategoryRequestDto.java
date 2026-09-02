package io.skilled.skilledit.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record CreateCategoryRequestDto(
        @NotBlank(message = "Category name is required")
        String categoryName,

        String description,

        @NotNull(message = "Display order is required")
        Integer displayOrder,

        Boolean active
) {
}
