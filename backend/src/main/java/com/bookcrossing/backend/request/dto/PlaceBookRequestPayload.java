package com.bookcrossing.backend.request.dto;

import com.bookcrossing.backend.request.RequestType;
import jakarta.validation.constraints.NotNull;

public record PlaceBookRequestPayload(
    @NotNull Long requestedBookId,
    @NotNull RequestType requestType,
    Long offeredBookId
) {}
