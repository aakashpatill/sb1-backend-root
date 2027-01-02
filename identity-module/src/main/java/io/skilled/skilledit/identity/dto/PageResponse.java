package io.skilled.skilledit.identity.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import org.springframework.data.domain.Page;

import java.util.List;
import java.util.function.Function;

@Schema(name = "AdminUserPage", description = "One page of users.")
public record PageResponse<T>(
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) List<T> content,
        @Schema(description = "Zero-based page number.", example = "0", requiredMode = Schema.RequiredMode.REQUIRED) int page,
        @Schema(example = "20", requiredMode = Schema.RequiredMode.REQUIRED) int size,
        @Schema(example = "42", requiredMode = Schema.RequiredMode.REQUIRED) long totalElements,
        @Schema(example = "3", requiredMode = Schema.RequiredMode.REQUIRED) int totalPages
) {
    public static <E, T> PageResponse<T> of(Page<E> page, Function<E, T> mapper) {
        return new PageResponse<>(page.getContent().stream().map(mapper).toList(), page.getNumber(), page.getSize(),
                page.getTotalElements(), page.getTotalPages());
    }
}
