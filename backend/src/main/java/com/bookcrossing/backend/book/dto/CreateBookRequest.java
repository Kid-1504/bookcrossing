package com.bookcrossing.backend.book.dto;

import com.bookcrossing.backend.book.BookCondition;
import com.bookcrossing.backend.book.OfferType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record CreateBookRequest(
    @NotBlank @Size(max = 255) String title,
    @NotBlank @Size(max = 255) String author,
    @Size(max = 8000) String description,
    @NotNull BookCondition condition,
    @NotNull OfferType offerType
) {}
