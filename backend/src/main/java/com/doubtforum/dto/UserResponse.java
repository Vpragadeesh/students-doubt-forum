package com.doubtforum.dto;

import com.doubtforum.entity.User;

public record UserResponse(Long id, String name, String email, int reputation, String role) {

    public static UserResponse from(User user) {
        return new UserResponse(user.getId(), user.getName(), user.getEmail(), user.getReputation(), user.getRole().name());
    }
}
