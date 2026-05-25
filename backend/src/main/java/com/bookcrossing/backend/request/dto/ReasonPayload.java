package com.bookcrossing.backend.request.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ReasonPayload(
    @NotBlank @Size(max = 2000) String reason
) {}
