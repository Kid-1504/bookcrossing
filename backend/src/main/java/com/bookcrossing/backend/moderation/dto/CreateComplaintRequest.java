package com.bookcrossing.backend.moderation.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreateComplaintRequest(
    @NotBlank @Size(max = 8000) String description,
    Long reportedUserId,
    Long exchangeTransactionId
) {}
