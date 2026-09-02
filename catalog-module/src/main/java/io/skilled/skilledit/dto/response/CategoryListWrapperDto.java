package io.skilled.skilledit.dto.response;

import java.util.List;

public record CategoryListWrapperDto(
        List<CategoryResponseDto> categories
) {
}
