package com.doubtforum.security;

import org.springframework.security.core.Authentication;

/**
 * Single way controllers obtain the authenticated user id.
 * The JWT filter sets the principal to the user id (a Long).
 */
public final class CurrentUser {

    private CurrentUser() {
    }

    public static Long idOrNull(Authentication authentication) {
        if (authentication == null) {
            return null;
        }
        Object principal = authentication.getPrincipal();
        return principal instanceof Long userId ? userId : null;
    }
}
