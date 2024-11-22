package com.doubtforum.dto;

import com.doubtforum.entity.User;

import java.time.Instant;
import java.util.List;

public record UserProfileResponse(
        Long id,
        String name,
        String role,
        int reputation,
        long questionCount,
        long answerCount,
        long acceptedCount,
        List<String> badges,
        Instant createdAt) {

    public static UserProfileResponse from(User user, long questionCount, long answerCount,
                                           long acceptedCount, List<String> badges) {
        return new UserProfileResponse(
                user.getId(),
                user.getName(),
                user.getRole().name(),
                user.getReputation(),
                questionCount,
                answerCount,
                acceptedCount,
                badges,
                user.getCreatedAt());
    }
}
