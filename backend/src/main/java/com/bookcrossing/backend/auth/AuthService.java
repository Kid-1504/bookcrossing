package com.bookcrossing.backend.auth;

import com.bookcrossing.backend.auth.dto.AuthResponse;
import com.bookcrossing.backend.auth.dto.LoginRequest;
import com.bookcrossing.backend.auth.dto.RefreshRequest;
import com.bookcrossing.backend.auth.dto.RegisterRequest;
import com.bookcrossing.backend.city.CityService;
import com.bookcrossing.backend.user.User;
import com.bookcrossing.backend.user.UserRepository;
import com.bookcrossing.backend.user.UserRole;
import java.time.LocalDateTime;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final AuthTokenRepository authTokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final CityService cityService;
    private final long accessTokenTtlMinutes;
    private final long refreshTokenTtlDays;

    public AuthService(
        UserRepository userRepository,
        AuthTokenRepository authTokenRepository,
        PasswordEncoder passwordEncoder,
        CityService cityService,
        @Value("${app.auth.access-token-ttl-minutes}") long accessTokenTtlMinutes,
        @Value("${app.auth.refresh-token-ttl-days}") long refreshTokenTtlDays
    ) {
        this.userRepository = userRepository;
        this.authTokenRepository = authTokenRepository;
        this.passwordEncoder = passwordEncoder;
        this.cityService = cityService;
        this.accessTokenTtlMinutes = accessTokenTtlMinutes;
        this.refreshTokenTtlDays = refreshTokenTtlDays;
    }

    @Transactional
    public AuthResponse register(RegisterRequest request) {
        userRepository.findByEmail(request.email().toLowerCase())
            .ifPresent(user -> {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "Email is already registered");
            });
        validateCity(request.city());

        User user = new User();
        user.setFamilyName(request.familyName().trim());
        user.setFirstName(request.firstName().trim());
        user.setEmail(request.email().trim().toLowerCase());
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        user.setCity(request.city().trim());
        user.setRating(5);
        user.setTotalExchanges(0);
        user.setReliabilityFinalizedCount(0);
        user.setReliabilityProblemCount(0);
        user.setUnreliable(false);
        user.setBlocked(false);
        user.setRole(UserRole.USER);
        user.setRegDate(LocalDateTime.now());
        User savedUser = userRepository.save(user);

        return createSession(savedUser);
    }

    @Transactional
    public AuthResponse login(LoginRequest request) {
        User user = userRepository.findByEmail(request.email().trim().toLowerCase())
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid credentials"));
        if (!passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid credentials");
        }
        if (user.isBlocked()) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "User is blocked");
        }
        return createSession(user);
    }

    @Transactional
    public AuthResponse refresh(RefreshRequest request) {
        AuthToken token = authTokenRepository.findByRefreshTokenAndRevokedFalse(request.refreshToken())
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid refresh token"));

        if (token.getRefreshExpiresAt().isBefore(LocalDateTime.now()) || token.getUser().isBlocked()) {
            token.setRevoked(true);
            authTokenRepository.save(token);
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Refresh token expired");
        }

        token.setRevoked(true);
        authTokenRepository.save(token);
        return createSession(token.getUser());
    }

    @Transactional
    public void logout(String refreshToken) {
        authTokenRepository.findByRefreshTokenAndRevokedFalse(refreshToken).ifPresent(token -> {
            token.setRevoked(true);
            authTokenRepository.save(token);
        });
    }

    @Transactional
    public void logoutByAccessToken(String accessToken) {
        authTokenRepository.findByAccessTokenAndRevokedFalse(accessToken).ifPresent(token -> {
            token.setRevoked(true);
            authTokenRepository.save(token);
        });
    }

    private AuthResponse createSession(User user) {
        LocalDateTime now = LocalDateTime.now();

        AuthToken token = new AuthToken();
        token.setUser(user);
        token.setAccessToken(UUID.randomUUID().toString().replace("-", ""));
        token.setRefreshToken(UUID.randomUUID().toString().replace("-", ""));
        token.setAccessExpiresAt(now.plusMinutes(accessTokenTtlMinutes));
        token.setRefreshExpiresAt(now.plusDays(refreshTokenTtlDays));
        token.setCreatedAt(now);
        token.setRevoked(false);

        AuthToken saved = authTokenRepository.save(token);

        return new AuthResponse(
            saved.getAccessToken(),
            saved.getRefreshToken(),
            saved.getAccessExpiresAt(),
            saved.getRefreshExpiresAt()
        );
    }

    private void validateCity(String city) {
        if (!cityService.isValidCity(city.trim())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "City is not supported");
        }
    }
}
