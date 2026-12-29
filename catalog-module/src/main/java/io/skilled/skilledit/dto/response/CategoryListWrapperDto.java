package io.skilled.skilledit.dto.response;

import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;

@Schema(name = "CategoryList", description = "All categories.")
public record CategoryListWrapperDto(
        @ArraySchema(arraySchema = @Schema(description = "The categories.", requiredMode = Schema.RequiredMode.REQUIRED))
        List<CategoryResponseDto> categories
) {
}
