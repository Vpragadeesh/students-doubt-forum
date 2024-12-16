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
        List<TopTagResponse> topTags,
        Instant createdAt) {

    public static UserProfileResponse from(User user, long questionCount, long answerCount,
                                           long acceptedCount, List<String> badges) {
        return from(user, questionCount, answerCount, acceptedCount, badges, List.of());
    }

    public static UserProfileResponse from(User user, long questionCount, long answerCount,
                                           long acceptedCount, List<String> badges,
                                           List<TopTagResponse> topTags) {
        return new UserProfileResponse(
                user.getId(),
                user.getName(),
                user.getRole().name(),
                user.getReputation(),
                questionCount,
                answerCount,
                acceptedCount,
                badges,
                topTags == null ? List.of() : topTags,
                user.getCreatedAt());
    }
}
