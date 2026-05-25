package com.bookcrossing.backend.review.dto;

public record TransactionReviewStatusResponse(
    long exchangeTransactionId,
    boolean canReview,
    boolean alreadyReviewed,
    Long revieweeId,
    String revieweeFirstName,
    String revieweeFamilyName
) {}
