package com.bookcrossing.backend.request.dto;

import com.bookcrossing.backend.user.User;

public record UserBrief(
    long id,
    String firstName,
    String familyName,
    String email,
    int rating,
    boolean unreliable
) {
    public static final UserBrief DELETED = new UserBrief(
        0,
        "Удалённый",
        "пользователь",
        "",
        0,
        false
    );

    public static UserBrief from(User user) {
        if (user == null) {
            return DELETED;
        }
        return new UserBrief(
            user.getId(),
            user.getFirstName(),
            user.getFamilyName(),
            user.getEmail(),
            user.getRating(),
            user.isUnreliable()
        );
    }
}
