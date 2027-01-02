package io.skilled.skilledit.identity.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

@Schema(name = "LoginRequest", description = "Email/password sign-in.")
public record LoginRequest(
        @Schema(description = "Email address (case-insensitive).", example = "ada@example.com",
                requiredMode = Schema.RequiredMode.REQUIRED)
        @NotBlank(message = "email is required")
        @Size(max = 320, message = "email must be at most 320 characters") String email,

        @Schema(description = "Password.", example = "correct-horse-battery", format = "password",
                requiredMode = Schema.RequiredMode.REQUIRED)
        @NotBlank(message = "password is required")
        @Size(max = 72, message = "password must be at most 72 characters") String password
) {
    public LoginRequest {
        email = email == null ? null : email.trim();
    }

    @Override
    public String toString() {
        return "LoginRequest[email=" + email + ", password=[REDACTED]]";
    }
}
