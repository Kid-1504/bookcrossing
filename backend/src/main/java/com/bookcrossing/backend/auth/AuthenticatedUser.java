package com.bookcrossing.backend.auth;

import com.bookcrossing.backend.user.UserRole;

public record AuthenticatedUser(Long id, String email, UserRole role) {

    public boolean isModerator() {
        return role == UserRole.MODERATOR || role == UserRole.ADMIN;
    }
}
