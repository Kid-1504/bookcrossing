package com.bookcrossing.backend.moderation.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record BlockUserRequest(
    @NotBlank @Size(max = 8000) String reason
) {}
