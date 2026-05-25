package com.bookcrossing.backend.request.dto;

import com.bookcrossing.backend.request.RequestStatus;
import com.bookcrossing.backend.request.RequestType;
import java.time.Instant;

public record BookRequestResponse(
    long id,
    RequestType requestType,
    RequestStatus status,
    Instant expiresAt,
    Instant createdAt,
    Instant updatedAt,
    String rejectionReason,
    String cancellationReason,
    Long cancelledByUserId,
    Long transactionId,
    UserBrief requester,
    BookBrief requestedBook,
    BookBrief offeredBook
) {}
