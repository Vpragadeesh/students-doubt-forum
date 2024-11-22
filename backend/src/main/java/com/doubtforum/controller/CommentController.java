package com.doubtforum.controller;

import com.doubtforum.dto.CommentRequest;
import com.doubtforum.dto.CommentResponse;
import com.doubtforum.security.CurrentUser;
import com.doubtforum.service.CommentService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class CommentController {

    private final CommentService commentService;

    public CommentController(CommentService commentService) {
        this.commentService = commentService;
    }

    @PostMapping("/api/questions/{id}/comments")
    @ResponseStatus(HttpStatus.CREATED)
    public CommentResponse createOnQuestion(@PathVariable Long id,
                                            @Valid @RequestBody CommentRequest request,
                                            Authentication authentication) {
        return commentService.createQuestionComment(id, CurrentUser.idOrNull(authentication), request);
    }

    @PostMapping("/api/answers/{id}/comments")
    @ResponseStatus(HttpStatus.CREATED)
    public CommentResponse createOnAnswer(@PathVariable Long id,
                                          @Valid @RequestBody CommentRequest request,
                                          Authentication authentication) {
        return commentService.createAnswerComment(id, CurrentUser.idOrNull(authentication), request);
    }
}
