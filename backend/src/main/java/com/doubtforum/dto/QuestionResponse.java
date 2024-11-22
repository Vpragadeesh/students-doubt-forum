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
        List<CommentResponse> comments,
        int voteScore,
        Integer userVote,
        int viewCount,
        boolean bookmarked,
        String courseCode,
        String semester,
        Instant createdAt,
        Instant updatedAt) {

    public static QuestionResponse from(Question question, long answerCount, Long acceptedAnswerId) {
        return from(question, answerCount, acceptedAnswerId, List.of(), List.of(), null, false);
    }

    public static QuestionResponse from(Question question, long answerCount, Long acceptedAnswerId,
                                        List<AnswerResponse> answers) {
        return from(question, answerCount, acceptedAnswerId, answers, List.of(), null, false);
    }

    public static QuestionResponse from(Question question, long answerCount, Long acceptedAnswerId,
                                        List<AnswerResponse> answers, List<CommentResponse> comments,
                                        Integer userVote, boolean bookmarked) {
        List<TagResponse> tags = question.getTags().stream()
                .sorted(Comparator.comparing(tag -> tag.getName()))
                .map(tag -> TagResponse.from(tag, 0))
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
                comments == null ? List.of() : comments,
                question.getVoteScore(),
                userVote,
                question.getViewCount(),
                bookmarked,
                question.getCourseCode(),
                question.getSemester(),
                question.getCreatedAt(),
                question.getUpdatedAt());
    }
}
