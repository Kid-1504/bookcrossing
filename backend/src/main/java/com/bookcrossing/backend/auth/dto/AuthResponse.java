package com.bookcrossing.backend.auth.dto;

import java.time.LocalDateTime;

public record AuthResponse(
    String accessToken,
    String refreshToken,
    LocalDateTime accessExpiresAt,
    LocalDateTime refreshExpiresAt
) {
}
