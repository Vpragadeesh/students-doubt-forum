package com.doubtforum.dto;

import com.doubtforum.entity.User;

/**
 * Public author shape for question/answer payloads. Deliberately excludes
 * email: login credentials must not be published to anonymous readers.
 */
public record PublicUserResponse(Long id, String name, int reputation, String role) {

    public static PublicUserResponse from(User user) {
        return new PublicUserResponse(user.getId(), user.getName(), user.getReputation(), user.getRole().name());
    }
}
