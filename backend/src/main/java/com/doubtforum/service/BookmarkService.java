package com.doubtforum.service;

import com.doubtforum.dto.QuestionResponse;
import com.doubtforum.entity.Bookmark;
import com.doubtforum.entity.Question;
import com.doubtforum.entity.User;
import com.doubtforum.exception.ResourceNotFoundException;
import com.doubtforum.repository.BookmarkRepository;
import com.doubtforum.repository.QuestionRepository;
import com.doubtforum.repository.UserRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class BookmarkService {

    private final BookmarkRepository bookmarkRepository;
    private final QuestionRepository questionRepository;
    private final UserRepository userRepository;
    private final QuestionService questionService;

    public BookmarkService(BookmarkRepository bookmarkRepository, QuestionRepository questionRepository,
                           UserRepository userRepository, QuestionService questionService) {
        this.bookmarkRepository = bookmarkRepository;
        this.questionRepository = questionRepository;
        this.userRepository = userRepository;
        this.questionService = questionService;
    }

    /** Toggles the bookmark; returns the new bookmarked state. */
    @Transactional
    public boolean toggleBookmark(Long questionId, Long userId) {
        Question question = questionRepository.findById(questionId)
                .orElseThrow(() -> new ResourceNotFoundException("Question not found"));
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        var existing = bookmarkRepository.findByUserIdAndQuestionId(userId, questionId);
        if (existing.isPresent()) {
            bookmarkRepository.delete(existing.get());
            return false;
        }
        Bookmark bookmark = new Bookmark();
        bookmark.setUser(user);
        bookmark.setQuestion(question);
        bookmarkRepository.save(bookmark);
        return true;
    }

    @Transactional(readOnly = true)
    public Page<QuestionResponse> listBookmarks(Long userId, Pageable pageable) {
        if (!userRepository.existsById(userId)) {
            throw new ResourceNotFoundException("User not found");
        }
        return bookmarkRepository.findBookmarkedQuestions(userId, pageable)
                .map(question -> questionService.toResponse(question, userId));
    }
}
