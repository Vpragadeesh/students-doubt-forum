package com.doubtforum.controller;

import com.doubtforum.dto.QuestionRequest;
import com.doubtforum.dto.QuestionResponse;
import com.doubtforum.dto.VoteRequest;
import com.doubtforum.security.CurrentUser;
import com.doubtforum.service.BookmarkService;
import com.doubtforum.service.QuestionService;
import com.doubtforum.service.VoteService;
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
import java.util.Map;

@RestController
@RequestMapping("/api/questions")
public class QuestionController {

    private final QuestionService questionService;
    private final VoteService voteService;
    private final BookmarkService bookmarkService;

    public QuestionController(QuestionService questionService, VoteService voteService,
                              BookmarkService bookmarkService) {
        this.questionService = questionService;
        this.voteService = voteService;
        this.bookmarkService = bookmarkService;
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
            @RequestParam(required = false) String course,
            @RequestParam(required = false) String semester,
            @RequestParam(required = false, defaultValue = "false") boolean unanswered,
            @RequestParam(required = false) Integer answersMin,
            @RequestParam(required = false) Integer answersMax,
            @RequestParam(required = false) Integer scoreMin,
            @RequestParam(required = false, defaultValue = "newest") String sort,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            Authentication authentication) {
        List<String> tags = tag == null ? List.of() : Arrays.stream(tag.split(","))
                .map(String::trim)
                .filter(value -> !value.isEmpty())
                .toList();
        String sortProperty = switch (sort) {
            case "active" -> "updatedAt";
            case "votes" -> "voteScore";
            default -> "createdAt";
        };
        int cappedSize = Math.max(1, Math.min(size, 100));
        PageRequest pageable = PageRequest.of(page, cappedSize, Sort.by(Sort.Direction.DESC, sortProperty));
        String operatorQuery = q == null ? "" : q;
        if (answersMin != null) {
            operatorQuery += " answers:>=" + answersMin;
        }
        if (answersMax != null) {
            operatorQuery += " answers:<=" + answersMax;
        }
        if (scoreMin != null) {
            operatorQuery += " score:>=" + scoreMin;
        }
        return questionService.listQuestions(tags, operatorQuery.trim(), course, semester, unanswered,
                pageable, CurrentUser.idOrNull(authentication));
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

    @PostMapping("/{id}/vote")
    public QuestionResponse vote(@PathVariable Long id,
                                 @Valid @RequestBody VoteRequest request,
                                 Authentication authentication) {
        return voteService.voteOnQuestion(id, CurrentUser.idOrNull(authentication), request.value());
    }

    @PostMapping("/{id}/bookmark")
    public Map<String, Boolean> bookmark(@PathVariable Long id, Authentication authentication) {
        boolean bookmarked = bookmarkService.toggleBookmark(id, CurrentUser.idOrNull(authentication));
        return Map.of("bookmarked", bookmarked);
    }
}
