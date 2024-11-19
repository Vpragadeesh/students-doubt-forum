package com.doubtforum.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record AnswerRequest(
        @NotBlank @Size(max = 10000) String bodyMd,
        Long parentAnswerId) {
}
