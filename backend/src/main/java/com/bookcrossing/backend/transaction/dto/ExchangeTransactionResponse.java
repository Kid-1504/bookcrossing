package com.bookcrossing.backend.transaction.dto;

import com.bookcrossing.backend.request.RequestType;
import com.bookcrossing.backend.request.dto.BookBrief;
import com.bookcrossing.backend.request.dto.UserBrief;
import com.bookcrossing.backend.transaction.TransactionStatus;
import java.time.Instant;

public record ExchangeTransactionResponse(
    long id,
    long bookRequestId,
    RequestType requestType,
    TransactionStatus status,
    boolean ownerConfirmed,
    boolean requesterConfirmed,
    Instant deadlineAt,
    Instant createdAt,
    Instant updatedAt,
    String cancellationReason,
    UserBrief owner,
    UserBrief requester,
    BookBrief requestedBook,
    BookBrief offeredBook,
    String nextActionForCurrentUser
) {}
