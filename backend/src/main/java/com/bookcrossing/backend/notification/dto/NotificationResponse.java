package com.bookcrossing.backend.notification.dto;

import com.bookcrossing.backend.notification.NotificationReferenceType;
import com.bookcrossing.backend.notification.NotificationType;
import java.time.Instant;

public record NotificationResponse(
    Long id,
    NotificationType type,
    String title,
    String message,
    NotificationReferenceType referenceType,
    Long referenceId,
    boolean read,
    Instant createdAt
) {}
