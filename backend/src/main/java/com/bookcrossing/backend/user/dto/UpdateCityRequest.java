package com.bookcrossing.backend.user.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record UpdateCityRequest(
    @NotBlank @Size(max = 120) String city
) {
}
