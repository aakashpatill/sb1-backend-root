package io.skilled.skilledit.identity.dto;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(name = "AuthResponse", description = """
        A signed-in session. Send `accessToken` as `Authorization: Bearer <accessToken>`. The refresh token is
        never in the body: it is set as the HttpOnly `skilledit_rt` cookie, used by `refreshSession`.""")
public record AuthResponse(
        @Schema(description = "RS256 JWT access token.", example = "eyJhbGciOiJSUzI1NiIsImtpZCI6Ii4uLiJ9...",
                requiredMode = Schema.RequiredMode.REQUIRED)
        String accessToken,

        @Schema(description = "Always `Bearer`.", example = "Bearer", requiredMode = Schema.RequiredMode.REQUIRED)
        String tokenType,

        @Schema(description = "Seconds until `accessToken` expires.", example = "900", requiredMode = Schema.RequiredMode.REQUIRED)
        long expiresInSeconds,

        @Schema(requiredMode = Schema.RequiredMode.REQUIRED)
        UserResponse user
) {
    public static final String BEARER = "Bearer";
}
