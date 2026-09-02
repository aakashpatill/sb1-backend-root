package io.skilled.skilledit.dto.response;

public record CategoryResponseDto(String categoryId, String categoryName, String description, Integer displayOrder, Boolean active) {
}
