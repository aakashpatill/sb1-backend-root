package io.skilled.skilledit.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;
import org.springframework.data.domain.Page;

import java.util.List;

@Schema(name = "AdminCoursePage", description = "One page of courses.")
public record AdminCoursePage(
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) List<AdminCourseResponse> content,
        @Schema(description = "Zero-based page number.", example = "0", requiredMode = Schema.RequiredMode.REQUIRED) int page,
        @Schema(example = "20", requiredMode = Schema.RequiredMode.REQUIRED) int size,
        @Schema(example = "42", requiredMode = Schema.RequiredMode.REQUIRED) long totalElements,
        @Schema(example = "3", requiredMode = Schema.RequiredMode.REQUIRED) int totalPages
) {
    public static AdminCoursePage of(Page<AdminCourseResponse> page) {
        return new AdminCoursePage(page.getContent(), page.getNumber(), page.getSize(), page.getTotalElements(),
                page.getTotalPages());
    }
}
