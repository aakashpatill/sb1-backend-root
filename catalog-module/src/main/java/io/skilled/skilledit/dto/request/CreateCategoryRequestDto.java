package io.skilled.skilledit.dto.request;

import jakarta.validation.constraints.NotBlank;

public record CreateCategoryRequestDto(
        @NotBlank(message = "Category name is required")
        String categoryName,

        String description,

        Boolean active
) {
}
