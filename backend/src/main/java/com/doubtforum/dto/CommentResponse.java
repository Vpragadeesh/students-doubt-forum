package com.doubtforum.dto;

import com.doubtforum.entity.Comment;

import java.time.Instant;

public record CommentResponse(
        Long id,
        String bodyMd,
        PublicUserResponse author,
        Instant createdAt) {

    public static CommentResponse from(Comment comment) {
        return new CommentResponse(
                comment.getId(),
                comment.getBodyMd(),
                PublicUserResponse.from(comment.getAuthor()),
                comment.getCreatedAt());
    }
}
