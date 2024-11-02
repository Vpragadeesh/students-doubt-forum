package com.doubtforum.controller;

import com.doubtforum.dto.AnswerRequest;
import com.doubtforum.dto.AnswerResponse;
import com.doubtforum.security.CurrentUser;
import com.doubtforum.service.AnswerService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/questions/{questionId}/answers")
public class AnswerController {

    private final AnswerService answerService;

    public AnswerController(AnswerService answerService) {
        this.answerService = answerService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public AnswerResponse create(@PathVariable Long questionId,
                                 @Valid @RequestBody AnswerRequest request,
                                 Authentication authentication) {
        return answerService.createAnswer(questionId, CurrentUser.idOrNull(authentication), request);
    }
}
