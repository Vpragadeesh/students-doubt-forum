package com.doubtforum.controller;

import com.doubtforum.dto.QuestionRequest;
import com.doubtforum.dto.QuestionResponse;
import com.doubtforum.security.CurrentUser;
import com.doubtforum.service.QuestionService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.Arrays;
import java.util.List;

@RestController
@RequestMapping("/api/questions")
public class QuestionController {

    private final QuestionService questionService;

    public QuestionController(QuestionService questionService) {
        this.questionService = questionService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public QuestionResponse create(@Valid @RequestBody QuestionRequest request, Authentication authentication) {
        return questionService.createQuestion(CurrentUser.idOrNull(authentication), request);
    }

    @GetMapping
    public Page<QuestionResponse> list(
            @RequestParam(required = false) String tag,
            @RequestParam(required = false) String q,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        List<String> tags = tag == null ? List.of() : Arrays.stream(tag.split(","))
                .map(String::trim)
                .filter(value -> !value.isEmpty())
                .toList();
        PageRequest pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt"));
        return questionService.listQuestions(tags, q, pageable);
    }

    @GetMapping("/{id}")
    public QuestionResponse get(@PathVariable Long id, Authentication authentication) {
        return questionService.getQuestionDetail(id, CurrentUser.idOrNull(authentication));
    }

    @PutMapping("/{id}")
    public QuestionResponse update(@PathVariable Long id,
                                   @Valid @RequestBody QuestionRequest request,
                                   Authentication authentication) {
        return questionService.updateQuestion(id, CurrentUser.idOrNull(authentication), request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id, Authentication authentication) {
        questionService.deleteQuestion(id, CurrentUser.idOrNull(authentication));
    }
}
