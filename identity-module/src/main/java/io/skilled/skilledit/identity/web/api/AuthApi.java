package io.skilled.skilledit.identity.web.api;

import io.skilled.skilledit.identity.dto.AuthResponse;
import io.skilled.skilledit.identity.dto.GoogleSignInRequest;
import io.skilled.skilledit.identity.dto.LoginRequest;
import io.skilled.skilledit.identity.dto.RegisterRequest;
import io.skilled.skilledit.identity.dto.UserResponse;
import io.skilled.skilledit.security.AuthenticatedUser;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.headers.Header;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;

import static io.skilled.skilledit.openapi.OpenApiComponents.*;

/** OpenAPI documentation for {@code /api/v1/auth}. Routing lives in AuthController. */
@Tag(name = TAG_AUTH)
public interface AuthApi {

    String SET_COOKIE_DESCRIPTION = "Sets the HttpOnly `skilledit_rt` refresh-token cookie (path `/api/v1/auth`, "
            + "`SameSite=Lax`). Browsers store it automatically; send requests with credentials included.";

    @Operation(operationId = "register", summary = "Sign up with email and password",
            description = """
                    Creates an account and signs it in. Every account starts as a `LEARNER`. With
                    `registerAsInstructor`, `instructorStatus` is `PENDING` until an admin approves; until then
                    authoring endpoints answer `403`. The email is not verified yet.""")
    @ApiResponse(responseCode = "201", description = "Account created and signed in.",
            headers = @Header(name = "Set-Cookie", description = SET_COOKIE_DESCRIPTION, schema = @Schema(type = "string")))
    @ApiResponse(responseCode = "400", ref = REF_VALIDATION_FAILED)
    @ApiResponse(responseCode = "409", ref = REF_CONFLICT)
    ResponseEntity<AuthResponse> register(
            @io.swagger.v3.oas.annotations.parameters.RequestBody(description = "The account to create.", required = true)
            RegisterRequest request);

    @Operation(operationId = "login", summary = "Sign in with email and password",
            description = "Returns an access token and sets a new refresh-token cookie. A wrong email and a wrong "
                    + "password get the same `401`.")
    @ApiResponse(responseCode = "200", description = "Signed in.",
            headers = @Header(name = "Set-Cookie", description = SET_COOKIE_DESCRIPTION, schema = @Schema(type = "string")))
    @ApiResponse(responseCode = "400", ref = REF_VALIDATION_FAILED)
    @ApiResponse(responseCode = "401", ref = REF_UNAUTHORIZED)
    @ApiResponse(responseCode = "403", ref = REF_FORBIDDEN)
    ResponseEntity<AuthResponse> login(
            @io.swagger.v3.oas.annotations.parameters.RequestBody(description = "Credentials.", required = true)
            LoginRequest request);

    @Operation(operationId = "signInWithGoogle", summary = "Sign in with Google",
            description = """
                    Verifies a Google ID token and signs in, creating the account on first use. An existing
                    account with the same email is linked; if its email was never verified, its password is
                    removed (whoever set it may not own the email). `registerAsInstructor` asks for instructor
                    access if the user has not asked before.""")
    @ApiResponse(responseCode = "200", description = "Signed in.",
            headers = @Header(name = "Set-Cookie", description = SET_COOKIE_DESCRIPTION, schema = @Schema(type = "string")))
    @ApiResponse(responseCode = "400", ref = REF_VALIDATION_FAILED)
    @ApiResponse(responseCode = "401", ref = REF_UNAUTHORIZED)
    @ApiResponse(responseCode = "403", ref = REF_FORBIDDEN)
    @ApiResponse(responseCode = "409", ref = REF_CONFLICT)
    ResponseEntity<AuthResponse> google(
            @io.swagger.v3.oas.annotations.parameters.RequestBody(description = "The Google ID token.", required = true)
            GoogleSignInRequest request);

    @Operation(operationId = "refreshSession", summary = "Get a new access token",
            description = """
                    Uses the `skilledit_rt` cookie (sent by the browser; no body) to issue a new access token with
                    the user's current roles, and replaces the cookie. Call it when an access token expires or
                    after the user's roles change (e.g. instructor approval). Each refresh token works once:
                    reusing one ends the whole session. Send one refresh at a time.""")
    @ApiResponse(responseCode = "200", description = "New access token.",
            headers = @Header(name = "Set-Cookie", description = SET_COOKIE_DESCRIPTION, schema = @Schema(type = "string")))
    @ApiResponse(responseCode = "401", ref = REF_UNAUTHORIZED)
    @ApiResponse(responseCode = "403", ref = REF_FORBIDDEN)
    ResponseEntity<AuthResponse> refresh(@Parameter(hidden = true) String refreshToken);

    @Operation(operationId = "logout", summary = "Sign out",
            description = "Ends the session of the `skilledit_rt` cookie and clears the cookie. Access tokens already "
                    + "issued stay valid until they expire, so also drop the access token client-side.")
    @ApiResponse(responseCode = "204", description = "Signed out.",
            headers = @Header(name = "Set-Cookie", description = "Clears the refresh-token cookie.", schema = @Schema(type = "string")))
    ResponseEntity<Void> logout(@Parameter(hidden = true) String refreshToken);

    @Operation(operationId = "getCurrentUser", summary = "Get the signed-in user",
            description = "Returns the caller's account, read from the database (roles and `instructorStatus` are current, "
                    + "even if the access token is older).",
            security = @SecurityRequirement(name = BEARER_AUTH))
    @ApiResponse(responseCode = "200", description = "The signed-in user.")
    @ApiResponse(responseCode = "401", ref = REF_UNAUTHORIZED)
    @ApiResponse(responseCode = "404", ref = REF_NOT_FOUND)
    ResponseEntity<UserResponse> me(@Parameter(hidden = true) AuthenticatedUser user);
}
