package com.doubtforum.controller;

import com.doubtforum.dto.AnswerResponse;
import com.doubtforum.dto.QuestionResponse;
import com.doubtforum.dto.UserProfileResponse;
import com.doubtforum.security.CurrentUser;
import com.doubtforum.service.BookmarkService;
import com.doubtforum.service.UserService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/users")
public class UserController {

    private final UserService userService;
    private final BookmarkService bookmarkService;

    public UserController(UserService userService, BookmarkService bookmarkService) {
        this.userService = userService;
        this.bookmarkService = bookmarkService;
    }

    @GetMapping("/me/bookmarks")
    public Page<QuestionResponse> myBookmarks(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            Authentication authentication) {
        int cappedSize = Math.max(1, Math.min(size, 100));
        return bookmarkService.listBookmarks(CurrentUser.idOrNull(authentication),
                PageRequest.of(page, cappedSize, Sort.unsorted()));
    }

    @GetMapping
    public Page<UserProfileResponse> list(
            @RequestParam(required = false) String q,
            @RequestParam(required = false, defaultValue = "reputation") String sort,
            @RequestParam(required = false) String role,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        int cappedSize = Math.max(1, Math.min(size, 100));
        return userService.listUsers(q, sort, role, PageRequest.of(page, cappedSize, Sort.unsorted()));
    }

    @GetMapping("/{id}")
    public UserProfileResponse profile(@PathVariable Long id) {
        return userService.getProfile(id);
    }

    @GetMapping("/{id}/questions")
    public Page<QuestionResponse> questions(
            @PathVariable Long id,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        int cappedSize = Math.max(1, Math.min(size, 100));
        return userService.recentQuestions(id, PageRequest.of(page, cappedSize, Sort.unsorted()));
    }

    @GetMapping("/{id}/answers")
    public java.util.List<AnswerResponse> answers(@PathVariable Long id) {
        return userService.recentAnswers(id);
    }
}
