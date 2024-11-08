package com.doubtforum.dto;

public record LeaderboardEntryResponse(
        int rank,
        String name,
        int reputation,
        long acceptedAnswerCount) {
}
