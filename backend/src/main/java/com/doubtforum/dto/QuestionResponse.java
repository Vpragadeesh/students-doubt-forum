package com.doubtforum.dto;

import com.doubtforum.entity.Question;

import java.time.Instant;
import java.util.Comparator;
import java.util.List;

public record QuestionResponse(
        Long id,
        String title,
        String bodyMd,
        UserResponse author,
        List<TagResponse> tags,
        long answerCount,
        Long acceptedAnswerId,
        Instant createdAt,
        Instant updatedAt) {

    public static QuestionResponse from(Question question, long answerCount, Long acceptedAnswerId) {
        List<TagResponse> tags = question.getTags().stream()
                .sorted(Comparator.comparing(tag -> tag.getName()))
                .map(TagResponse::from)
                .toList();
        return new QuestionResponse(
                question.getId(),
                question.getTitle(),
                question.getBodyMd(),
                UserResponse.from(question.getAuthor()),
                tags,
                answerCount,
                acceptedAnswerId,
                question.getCreatedAt(),
                question.getUpdatedAt());
    }
}
