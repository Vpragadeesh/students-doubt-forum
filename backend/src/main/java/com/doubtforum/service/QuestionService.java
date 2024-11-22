package com.doubtforum.service;

import com.doubtforum.dto.AnswerResponse;
import com.doubtforum.dto.CommentResponse;
import com.doubtforum.dto.QuestionRequest;
import com.doubtforum.dto.QuestionResponse;
import com.doubtforum.entity.Answer;
import com.doubtforum.entity.Question;
import com.doubtforum.entity.QuestionVote;
import com.doubtforum.entity.Tag;
import com.doubtforum.entity.User;
import com.doubtforum.exception.ForbiddenActionException;
import com.doubtforum.exception.ResourceNotFoundException;
import com.doubtforum.repository.AnswerRepository;
import com.doubtforum.repository.AnswerVoteRepository;
import com.doubtforum.repository.BookmarkRepository;
import com.doubtforum.repository.CommentRepository;
import com.doubtforum.repository.QuestionRepository;
import com.doubtforum.repository.QuestionVoteRepository;
import com.doubtforum.repository.UserRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;

@Service
public class QuestionService {

    private final QuestionRepository questionRepository;
    private final UserRepository userRepository;
    private final TagService tagService;
    private final AnswerRepository answerRepository;
    private final AnswerVoteRepository answerVoteRepository;
    private final QuestionVoteRepository questionVoteRepository;
    private final BookmarkRepository bookmarkRepository;
    private final CommentRepository commentRepository;
    private final AnswerService answerService;

    public QuestionService(QuestionRepository questionRepository, UserRepository userRepository,
                           TagService tagService, AnswerRepository answerRepository,
                           AnswerVoteRepository answerVoteRepository,
                           QuestionVoteRepository questionVoteRepository,
                           BookmarkRepository bookmarkRepository,
                           CommentRepository commentRepository,
                           AnswerService answerService) {
        this.questionRepository = questionRepository;
        this.userRepository = userRepository;
        this.tagService = tagService;
        this.answerRepository = answerRepository;
        this.answerVoteRepository = answerVoteRepository;
        this.questionVoteRepository = questionVoteRepository;
        this.bookmarkRepository = bookmarkRepository;
        this.commentRepository = commentRepository;
        this.answerService = answerService;
    }

    @Transactional(readOnly = true)
    public Page<QuestionResponse> listQuestions(List<String> tagSlugs, String q, String course,
                                                String semester, boolean unanswered, Pageable pageable,
                                                Long currentUserIdOrNull) {
        List<String> tags = tagSlugs == null ? List.of() : tagSlugs;
        String keyword = q == null ? "" : q.trim().toLowerCase(Locale.ROOT);
        String courseValue = course == null ? "" : course.trim().toLowerCase(Locale.ROOT);
        String semesterValue = semester == null ? "" : semester.trim().toLowerCase(Locale.ROOT);
        return questionRepository.findFiltered(tags, tags.size(), keyword, courseValue, semesterValue,
                        unanswered, pageable)
                .map(question -> toResponse(question, currentUserIdOrNull));
    }

    @Transactional(readOnly = true)
    public QuestionResponse getQuestion(Long id) {
        return toResponse(findQuestion(id), null);
    }

    @Transactional
    public QuestionResponse getQuestionDetail(Long id, Long currentUserIdOrNull) {
        Question question = findQuestion(id);
        if (currentUserIdOrNull == null || !question.getAuthor().getId().equals(currentUserIdOrNull)) {
            question.setViewCount(question.getViewCount() + 1);
        }
        List<AnswerResponse> answers = answerService.getAnswerTree(id, currentUserIdOrNull);
        List<CommentResponse> comments = commentRepository.findByQuestionIdOrderByCreatedAtAsc(id).stream()
                .map(CommentResponse::from)
                .toList();
        return toResponse(question, answers, comments, currentUserIdOrNull);
    }

    @Transactional
    public QuestionResponse createQuestion(Long authorId, QuestionRequest request) {
        Question question = new Question();
        question.setTitle(request.title().trim());
        question.setBodyMd(request.bodyMd());
        question.setAuthor(findUser(authorId));
        question.setCourseCode(normalizeOptional(request.courseCode()));
        question.setSemester(normalizeOptional(request.semester()));
        question.getTags().addAll(tagService.getOrCreateByNames(request.tags()));
        return toResponse(questionRepository.save(question), authorId);
    }

    @Transactional
    public QuestionResponse updateQuestion(Long id, Long authorId, QuestionRequest request) {
        Question question = findQuestion(id);
        requireAuthor(question, authorId);
        question.setTitle(request.title().trim());
        question.setBodyMd(request.bodyMd());
        question.setCourseCode(normalizeOptional(request.courseCode()));
        question.setSemester(normalizeOptional(request.semester()));
        List<Tag> tags = tagService.getOrCreateByNames(request.tags());
        question.getTags().clear();
        question.getTags().addAll(new LinkedHashSet<>(tags));
        return toResponse(question, authorId);
    }

    @Transactional
    public void deleteQuestion(Long id, Long authorId) {
        Question question = findQuestion(id);
        requireAuthor(question, authorId);
        // Remove dependent rows first so FK constraints do not block deletion.
        // Tags are shared rows and are kept.
        commentRepository.deleteByQuestionId(id);
        commentRepository.deleteByAnswerQuestionId(id);
        bookmarkRepository.deleteByQuestionId(id);
        questionVoteRepository.deleteByQuestionId(id);
        answerVoteRepository.deleteByAnswerQuestionId(id);
        answerRepository.deleteByQuestionId(id);
        questionRepository.delete(question);
    }

    public Question findQuestion(Long id) {
        return questionRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Question not found"));
    }

    public QuestionResponse toResponse(Question question, Long currentUserIdOrNull) {
        return toResponse(question, List.of(), List.of(), currentUserIdOrNull);
    }

    private QuestionResponse toResponse(Question question, List<AnswerResponse> answers,
                                        List<CommentResponse> comments, Long currentUserIdOrNull) {
        long answerCount = answerRepository.countByQuestionId(question.getId());
        Long acceptedAnswerId = answerRepository.findByQuestionIdAndIsAcceptedTrue(question.getId())
                .map(Answer::getId)
                .orElse(null);
        Integer userVote = null;
        boolean bookmarked = false;
        if (currentUserIdOrNull != null && question.getId() != null) {
            userVote = questionVoteRepository.findByQuestionIdAndUserId(question.getId(), currentUserIdOrNull)
                    .map(QuestionVote::getValue)
                    .orElse(null);
            bookmarked = bookmarkRepository.existsByUserIdAndQuestionId(currentUserIdOrNull, question.getId());
        }
        return QuestionResponse.from(question, answerCount, acceptedAnswerId, answers, comments,
                userVote, bookmarked);
    }

    private User findUser(Long userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
    }

    private void requireAuthor(Question question, Long authorId) {
        if (!question.getAuthor().getId().equals(authorId)) {
            throw new ForbiddenActionException("Only the author can change this question");
        }
    }

    private String normalizeOptional(String value) {
        if (value == null || value.trim().isEmpty()) {
            return null;
        }
        return value.trim();
    }
}
