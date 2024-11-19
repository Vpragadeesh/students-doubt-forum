package com.doubtforum.dto;

import com.doubtforum.entity.Question;

import java.time.Instant;
import java.util.Comparator;
import java.util.List;

public record QuestionResponse(
        Long id,
        String title,
        String bodyMd,
        PublicUserResponse author,
        List<TagResponse> tags,
        long answerCount,
        Long acceptedAnswerId,
        List<AnswerResponse> answers,
        Instant createdAt,
        Instant updatedAt) {

    public static QuestionResponse from(Question question, long answerCount, Long acceptedAnswerId) {
        return from(question, answerCount, acceptedAnswerId, List.of());
    }

    public static QuestionResponse from(Question question, long answerCount, Long acceptedAnswerId,
                                        List<AnswerResponse> answers) {
        List<TagResponse> tags = question.getTags().stream()
                .sorted(Comparator.comparing(tag -> tag.getName()))
                .map(TagResponse::from)
                .toList();
        return new QuestionResponse(
                question.getId(),
                question.getTitle(),
                question.getBodyMd(),
                PublicUserResponse.from(question.getAuthor()),
                tags,
                answerCount,
                acceptedAnswerId,
                answers == null ? List.of() : answers,
                question.getCreatedAt(),
                question.getUpdatedAt());
    }
}
