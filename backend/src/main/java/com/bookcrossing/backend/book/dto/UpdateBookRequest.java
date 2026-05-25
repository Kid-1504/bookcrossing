package com.bookcrossing.backend.book.dto;

import com.bookcrossing.backend.book.BookCondition;
import com.bookcrossing.backend.book.BookStatus;
import com.bookcrossing.backend.book.OfferType;
import jakarta.validation.constraints.Size;

public record UpdateBookRequest(
    @Size(max = 255) String title,
    @Size(max = 255) String author,
    @Size(max = 8000) String description,
    BookCondition condition,
    OfferType offerType,
    BookStatus status
) {}
