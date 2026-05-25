package com.bookcrossing.backend.review.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record CreateReviewRequest(
    @NotNull Long exchangeTransactionId,
    @NotNull @Min(1) @Max(5) Integer rating,
    @Size(max = 8000) String comment
) {}
