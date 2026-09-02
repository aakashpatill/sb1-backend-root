package io.skilled.skilledit.dto.response;

public record FieldErrorDto(
        String field,
        String message
) {
}
