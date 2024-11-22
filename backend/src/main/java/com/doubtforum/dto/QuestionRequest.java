package com.doubtforum.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.util.List;

public record QuestionRequest(
        @NotBlank @Size(max = 200) String title,
        @NotBlank @Size(max = 10000) String bodyMd,
        @Size(max = 5) List<String> tags,
        @Size(max = 20) String courseCode,
        @Size(max = 20) String semester) {
}
