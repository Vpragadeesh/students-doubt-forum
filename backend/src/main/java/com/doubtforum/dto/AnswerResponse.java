package com.doubtforum.dto;

import com.doubtforum.entity.Answer;

import java.time.Instant;
import java.util.List;

public record AnswerResponse(
        Long id,
        String bodyMd,
        PublicUserResponse author,
        Long questionId,
        Long parentAnswerId,
        int upvoteCount,
        boolean isAccepted,
        boolean upvotedByMe,
        List<AnswerResponse> replies,
        Instant createdAt) {

    public static AnswerResponse from(Answer answer, boolean upvotedByMe, List<AnswerResponse> replies) {
        return new AnswerResponse(
                answer.getId(),
                answer.getBodyMd(),
                PublicUserResponse.from(answer.getAuthor()),
                answer.getQuestion().getId(),
                answer.getParentAnswer() == null ? null : answer.getParentAnswer().getId(),
                answer.getUpvoteCount(),
                answer.isAccepted(),
                upvotedByMe,
                replies == null ? List.of() : replies,
                answer.getCreatedAt());
    }
}
