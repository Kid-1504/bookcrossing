package com.bookcrossing.backend.moderation.dto;

import com.bookcrossing.backend.moderation.ComplaintStatus;
import java.time.Instant;

public record ComplaintResponse(
    Long id,
    ComplaintStatus status,
    String description,
    Instant createdAt,
    Instant resolvedAt,
    String resolutionNote,
    Long reporterId,
    String reporterEmail,
    Long reportedUserId,
    String reportedUserEmail,
    Long exchangeTransactionId,
    Long resolvedById
) {}
