package com.bookcrossing.backend.request.dto;

public record BookBrief(
    long id,
    String title,
    String author,
    long ownerId,
    String ownerFirstName,
    String ownerFamilyName,
    int ownerRating,
    boolean ownerUnreliable
) {}
