package com.doubtforum.dto;

import jakarta.validation.constraints.NotNull;

public record VoteRequest(
        @NotNull Integer value) {
}
