package com.bookcrossing.backend.book.dto;

import com.bookcrossing.backend.book.BookCondition;
import com.bookcrossing.backend.book.BookStatus;
import com.bookcrossing.backend.book.OfferType;
import java.time.Instant;

public record BookResponse(
    Long id,
    String title,
    String author,
    String description,
    BookCondition condition,
    OfferType offerType,
    BookStatus status,
    Long ownerId,
    String ownerCity,
    String ownerFirstName,
    String ownerFamilyName,
    boolean hasCoverImage,
    Instant createdAt,
    Instant updatedAt
) {}
