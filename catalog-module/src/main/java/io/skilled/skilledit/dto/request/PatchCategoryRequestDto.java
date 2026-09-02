package io.skilled.skilledit.dto.request;

public record PatchCategoryRequestDto(
        String categoryName,
        String description,
        Integer displayOrder,
        Boolean active
) {
}
