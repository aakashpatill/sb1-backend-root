package io.skilled.skilledit.identity.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

@Schema(name = "GoogleSignInRequest", description = "Sign in (or sign up) with a Google ID token from Google Identity Services.")
public record GoogleSignInRequest(
        @Schema(description = "The `credential` returned by Google Identity Services.", example = "eyJhbGciOiJSUzI1NiIs...",
                requiredMode = Schema.RequiredMode.REQUIRED)
        @NotBlank(message = "idToken is required")
        @Size(max = 4096, message = "idToken is too long") String idToken,

        @Schema(description = "Ask to become an instructor (only applies if `instructorStatus` is `NONE`).",
                defaultValue = "false")
        // Boolean, not boolean: Jackson 3 rejects a missing primitive, and the checkbox is optional
        Boolean registerAsInstructor
) {
    public boolean wantsInstructor() {
        return Boolean.TRUE.equals(registerAsInstructor);
    }

    @Override
    public String toString() {
        return "GoogleSignInRequest[idToken=[REDACTED], registerAsInstructor=" + registerAsInstructor + "]";
    }
}
