package com.bookcrossing.backend.auth;

import java.time.LocalDateTime;
import java.util.Optional;
import org.springframework.stereotype.Service;

@Service
public class TokenAuthenticationService {

    private final AuthTokenRepository authTokenRepository;

    public TokenAuthenticationService(AuthTokenRepository authTokenRepository) {
        this.authTokenRepository = authTokenRepository;
    }

    public Optional<AuthenticatedUser> authenticateByAccessToken(String tokenValue) {
        return authTokenRepository.findByAccessTokenAndRevokedFalse(tokenValue)
            .filter(token -> token.getAccessExpiresAt().isAfter(LocalDateTime.now()))
            .filter(token -> !token.getUser().isBlocked())
            .map(token -> new AuthenticatedUser(
                token.getUser().getId(),
                token.getUser().getEmail(),
                token.getUser().getRole()
            ));
    }
}
