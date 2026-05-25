package com.bookcrossing.backend.auth;

import java.time.LocalDateTime;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class AuthTokenCleanupJob {

    private final AuthTokenRepository authTokenRepository;

    public AuthTokenCleanupJob(AuthTokenRepository authTokenRepository) {
        this.authTokenRepository = authTokenRepository;
    }

    @Scheduled(fixedDelay = 86400000)
    public void cleanupExpiredRefreshTokens() {
        authTokenRepository.deleteByRefreshExpiresAtBefore(LocalDateTime.now());
    }
}
