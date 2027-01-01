package io.skilled.skilledit.identity.web;

import io.skilled.skilledit.identity.dto.AuthResponse;
import io.skilled.skilledit.identity.dto.GoogleSignInRequest;
import io.skilled.skilledit.identity.dto.LoginRequest;
import io.skilled.skilledit.identity.dto.RegisterRequest;
import io.skilled.skilledit.identity.dto.UserResponse;
import io.skilled.skilledit.identity.service.AuthService;
import io.skilled.skilledit.identity.service.AuthSession;
import io.skilled.skilledit.identity.web.api.AuthApi;
import io.skilled.skilledit.security.AuthenticatedUser;
import io.skilled.skilledit.security.CurrentUser;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CookieValue;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/auth")
@RequiredArgsConstructor
public class AuthController implements AuthApi {

    private static final String REFRESH_COOKIE = "${skilledit.security.refresh.cookie-name:skilledit_rt}";

    private final AuthService authService;
    private final RefreshCookieFactory cookies;

    @Override
    @PostMapping("/register")
    public ResponseEntity<AuthResponse> register(@Valid @RequestBody RegisterRequest request) {
        return session(HttpStatus.CREATED, authService.register(request));
    }

    @Override
    @PostMapping("/login")
    public ResponseEntity<AuthResponse> login(@Valid @RequestBody LoginRequest request) {
        return session(HttpStatus.OK, authService.login(request));
    }

    @Override
    @PostMapping("/google")
    public ResponseEntity<AuthResponse> google(@Valid @RequestBody GoogleSignInRequest request) {
        return session(HttpStatus.OK, authService.googleSignIn(request));
    }

    @Override
    @PostMapping("/refresh")
    public ResponseEntity<AuthResponse> refresh(@CookieValue(name = REFRESH_COOKIE, required = false) String refreshToken) {
        return session(HttpStatus.OK, authService.refresh(refreshToken));
    }

    @Override
    @PostMapping("/logout")
    public ResponseEntity<Void> logout(@CookieValue(name = REFRESH_COOKIE, required = false) String refreshToken) {
        authService.logout(refreshToken);
        return ResponseEntity.noContent()
                .header(HttpHeaders.SET_COOKIE, cookies.clear().toString())
                .build();
    }

    @Override
    @GetMapping("/me")
    public ResponseEntity<UserResponse> me(@CurrentUser AuthenticatedUser user) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(authService.me(user.userId()));
    }

    private ResponseEntity<AuthResponse> session(HttpStatus status, AuthSession session) {
        return ResponseEntity.status(status)
                .header(HttpHeaders.SET_COOKIE, cookies.create(session.refreshToken()).toString())
                .cacheControl(CacheControl.noStore())
                .body(session.body());
    }
}
