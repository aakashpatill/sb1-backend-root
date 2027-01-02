package io.skilled.skilledit.identity.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

@Schema(name = "RegisterRequest", description = "Email/password sign-up.")
public record RegisterRequest(
        @Schema(description = "Email address; stored trimmed and lower-cased.", example = "ada@example.com",
                requiredMode = Schema.RequiredMode.REQUIRED)
        @NotBlank(message = "email is required") @Email(message = "email must be a valid email address")
        @Size(max = 320, message = "email must be at most 320 characters") String email,

        // BCrypt only uses the first 72 bytes; longer passwords would also make hashing a DoS vector
        @Schema(description = "Password, 8 to 72 characters.", example = "correct-horse-battery",
                minLength = 8, maxLength = 72, format = "password", requiredMode = Schema.RequiredMode.REQUIRED)
        @NotBlank(message = "password is required")
        @Size(min = 8, max = 72, message = "password must be 8 to 72 characters") String password,

        @Schema(description = "Display name.", example = "Ada Lovelace", requiredMode = Schema.RequiredMode.REQUIRED)
        @NotBlank(message = "fullName is required")
        @Size(max = 150, message = "fullName must be at most 150 characters") String fullName,

        @Schema(description = "Ask to become an instructor. The account starts with `instructorStatus` `PENDING` "
                + "and gets the `INSTRUCTOR` role once an admin approves.", defaultValue = "false")
        // Boolean, not boolean: Jackson 3 rejects a missing primitive, and the checkbox is optional
        Boolean registerAsInstructor
) {
    public RegisterRequest {
        // Trim before @Email runs, so " Ada@Example.com " is accepted and normalized
        email = email == null ? null : email.trim();
    }

    public boolean wantsInstructor() {
        return Boolean.TRUE.equals(registerAsInstructor);
    }

    @Override
    public String toString() {
        return "RegisterRequest[email=" + email + ", password=[REDACTED], fullName=" + fullName
                + ", registerAsInstructor=" + registerAsInstructor + "]";
    }
}
