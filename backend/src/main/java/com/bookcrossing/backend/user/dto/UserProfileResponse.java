package com.bookcrossing.backend.user.dto;

import com.bookcrossing.backend.user.UserRole;
import java.time.LocalDateTime;

public record UserProfileResponse(
    Long id,
    String familyName,
    String firstName,
    String email,
    String city,
    int rating,
    int totalExchanges,
    int reliabilityFinalizedCount,
    int reliabilityProblemCount,
    boolean unreliable,
    boolean blocked,
    UserRole role,
    LocalDateTime regDate
) {
}
