package com.doubtforum.controller;

import com.doubtforum.dto.AnswerRequest;
import com.doubtforum.dto.AnswerResponse;
import com.doubtforum.dto.VoteRequest;
import com.doubtforum.security.CurrentUser;
import com.doubtforum.service.AnswerService;
import com.doubtforum.service.VoteService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class AnswerController {

    private final AnswerService answerService;
    private final VoteService voteService;

    public AnswerController(AnswerService answerService, VoteService voteService) {
        this.answerService = answerService;
        this.voteService = voteService;
    }

    @PostMapping("/api/questions/{questionId}/answers")
    @ResponseStatus(HttpStatus.CREATED)
    public AnswerResponse create(@PathVariable Long questionId,
                                 @Valid @RequestBody AnswerRequest request,
                                 Authentication authentication) {
        return answerService.createAnswer(questionId, CurrentUser.idOrNull(authentication), request);
    }

    @PostMapping("/api/answers/{id}/upvote")
    public AnswerResponse upvote(@PathVariable Long id, Authentication authentication) {
        return voteService.toggleUpvote(id, CurrentUser.idOrNull(authentication));
    }

    @PostMapping("/api/answers/{id}/vote")
    public AnswerResponse vote(@PathVariable Long id,
                               @Valid @RequestBody VoteRequest request,
                               Authentication authentication) {
        return voteService.voteOnAnswer(id, CurrentUser.idOrNull(authentication), request.value());
    }

    @PatchMapping("/api/questions/{qId}/accept/{aId}")
    public AnswerResponse accept(@PathVariable Long qId, @PathVariable Long aId,
                                 Authentication authentication) {
        return answerService.acceptAnswer(qId, aId, CurrentUser.idOrNull(authentication));
    }
}
