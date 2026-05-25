package com.bookcrossing.backend.review.dto;

import java.time.Instant;

public record ReviewResponse(
    Long id,
    Long exchangeTransactionId,
    int rating,
    String comment,
    Instant createdAt,
    Long reviewerId,
    String reviewerFirstName,
    String reviewerFamilyName,
    Long revieweeId,
    String revieweeFirstName,
    String revieweeFamilyName
) {}
