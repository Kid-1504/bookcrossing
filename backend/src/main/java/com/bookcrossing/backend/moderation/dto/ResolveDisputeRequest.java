package com.bookcrossing.backend.moderation.dto;

import com.bookcrossing.backend.moderation.DisputeResolution;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record ResolveDisputeRequest(
    @NotNull DisputeResolution resolution,
    @NotBlank @Size(max = 8000) String reason,
    boolean blockOwner,
    boolean blockRequester
) {}
