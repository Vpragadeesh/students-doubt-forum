package com.doubtforum.dto;

public record LeaderboardEntryResponse(
        Long id,
        int rank,
        String name,
        int reputation,
        long acceptedAnswerCount) {
}
