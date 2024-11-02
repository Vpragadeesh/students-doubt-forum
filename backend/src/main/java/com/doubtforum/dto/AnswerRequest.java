package com.doubtforum.dto;

import jakarta.validation.constraints.NotBlank;

public record AnswerRequest(
        @NotBlank String bodyMd,
        Long parentAnswerId) {
}
