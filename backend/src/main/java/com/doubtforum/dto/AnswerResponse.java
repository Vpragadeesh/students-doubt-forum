package com.doubtforum.dto;

import com.doubtforum.entity.Answer;
import com.doubtforum.entity.UserRole;

import java.time.Instant;
import java.util.List;

public record AnswerResponse(
        Long id,
        String bodyMd,
        PublicUserResponse author,
        Long questionId,
        int upvoteCount,
        boolean isAccepted,
        boolean upvotedByMe,
        Integer userVote,
        boolean verified,
        List<CommentResponse> comments,
        Instant createdAt) {

    public static AnswerResponse from(Answer answer, Integer userVote, List<CommentResponse> comments) {
        return new AnswerResponse(
                answer.getId(),
                answer.getBodyMd(),
                PublicUserResponse.from(answer.getAuthor()),
                answer.getQuestion().getId(),
                answer.getUpvoteCount(),
                answer.isAccepted(),
                userVote != null && userVote == 1,
                userVote,
                answer.getAuthor().getRole() == UserRole.TEACHER,
                comments == null ? List.of() : comments,
                answer.getCreatedAt());
    }
}
