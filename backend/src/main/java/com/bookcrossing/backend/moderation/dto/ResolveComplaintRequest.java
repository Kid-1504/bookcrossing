package com.bookcrossing.backend.moderation.dto;

import com.bookcrossing.backend.moderation.ComplaintStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record ResolveComplaintRequest(
    @NotNull ComplaintStatus status,
    @NotBlank @Size(max = 8000) String reason
) {}
