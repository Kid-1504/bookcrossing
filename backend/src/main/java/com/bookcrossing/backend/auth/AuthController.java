package com.bookcrossing.backend.auth;

import com.bookcrossing.backend.auth.dto.AuthResponse;
import com.bookcrossing.backend.auth.dto.LoginRequest;
import com.bookcrossing.backend.auth.dto.RefreshRequest;
import com.bookcrossing.backend.auth.dto.RegisterRequest;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/auth")
public class AuthController {

    private static final String BEARER_PREFIX = "Bearer ";
    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/register")
    public AuthResponse register(@RequestBody @Valid RegisterRequest request) {
        return authService.register(request);
    }

    @PostMapping("/login")
    public AuthResponse login(@RequestBody @Valid LoginRequest request) {
        return authService.login(request);
    }

    @PostMapping("/refresh")
    public AuthResponse refresh(@RequestBody @Valid RefreshRequest request) {
        return authService.refresh(request);
    }

    @PostMapping("/logout")
    public void logout(
        @RequestHeader(value = "Authorization", required = false) String authorization,
        @RequestBody(required = false) RefreshRequest request
    ) {
        if (request != null && request.refreshToken() != null && !request.refreshToken().isBlank()) {
            authService.logout(request.refreshToken());
        }
        if (authorization != null && authorization.startsWith(BEARER_PREFIX)) {
            authService.logoutByAccessToken(authorization.substring(BEARER_PREFIX.length()));
        }
    }
}
