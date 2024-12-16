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
        ParsedSearch parsed = parseSearch(q);
        java.util.LinkedHashSet<String> tags = new java.util.LinkedHashSet<>();
        if (tagSlugs != null) {
            tags.addAll(tagSlugs);
        }
        tags.addAll(parsed.tags());
        List<String> tagList = List.copyOf(tags);
        String courseValue = course == null ? "" : course.trim().toLowerCase(Locale.ROOT);
        String semesterValue = semester == null ? "" : semester.trim().toLowerCase(Locale.ROOT);
        return questionRepository.findFiltered(tagList, tagList.size(), parsed.keyword(), courseValue, semesterValue,
                        unanswered,
                        parsed.hasScoreMin(), parsed.scoreMin(), parsed.hasScoreMax(), parsed.scoreMax(),
                        parsed.hasAnswersMin(), parsed.answersMin(), parsed.hasAnswersMax(), parsed.answersMax(),
                        parsed.acceptedOnly(), pageable)
                .map(question -> toResponse(question, currentUserIdOrNull));
    }

    private record ParsedSearch(List<String> tags, String keyword,
                                boolean hasScoreMin, int scoreMin, boolean hasScoreMax, int scoreMax,
                                boolean hasAnswersMin, int answersMin, boolean hasAnswersMax, int answersMax,
                                boolean acceptedOnly) {
    }

    /**
     * Parses Stack Overflow-style search operators out of the keyword:
     * tag:dsa, score:&gt;=5, answers:0, isaccepted:yes. Remaining words are
     * matched as a plain (lowercased) substring search.
     */
    static ParsedSearch parseSearch(String q) {
        List<String> tags = new java.util.ArrayList<>();
        List<String> keywordParts = new java.util.ArrayList<>();
        boolean hasScoreMin = false;
        int scoreMin = 0;
        boolean hasScoreMax = false;
        int scoreMax = 0;
        boolean hasAnswersMin = false;
        int answersMin = 0;
        boolean hasAnswersMax = false;
        int answersMax = 0;
        boolean acceptedOnly = false;

        if (q != null) {
            for (String token : q.trim().split("\\s+")) {
                if (token.isEmpty()) {
                    continue;
                }
                String lower = token.toLowerCase(Locale.ROOT);
                java.util.regex.Matcher scoreMatcher =
                        java.util.regex.Pattern.compile("^score:(>=|<=|>|<|=)?(-?\\d+)$").matcher(lower);
                java.util.regex.Matcher answersMatcher =
                        java.util.regex.Pattern.compile("^answers:(>=|<=|>|<|=)?(-?\\d+)$").matcher(lower);
                if (lower.startsWith("tag:") && lower.length() > 4) {
                    tags.add(lower.substring(4));
                } else if (scoreMatcher.matches()) {
                    int value = Integer.parseInt(scoreMatcher.group(2));
                    String op = scoreMatcher.group(1) == null ? "=" : scoreMatcher.group(1);
                    switch (op) {
                        case ">" -> { scoreMin = Math.max(scoreMin, value + 1); hasScoreMin = true; }
                        case ">=" -> { scoreMin = Math.max(scoreMin, value); hasScoreMin = true; }
                        case "<" -> { scoreMax = hasScoreMax ? Math.min(scoreMax, value - 1) : value - 1; hasScoreMax = true; }
                        case "<=" -> { scoreMax = hasScoreMax ? Math.min(scoreMax, value) : value; hasScoreMax = true; }
                        default -> {
                            scoreMin = Math.max(scoreMin, value); hasScoreMin = true;
                            scoreMax = hasScoreMax ? Math.min(scoreMax, value) : value; hasScoreMax = true;
                        }
                    }
                } else if (answersMatcher.matches()) {
                    int value = Integer.parseInt(answersMatcher.group(2));
                    String op = answersMatcher.group(1) == null ? "=" : answersMatcher.group(1);
                    switch (op) {
                        case ">" -> { answersMin = Math.max(answersMin, value + 1); hasAnswersMin = true; }
                        case ">=" -> { answersMin = Math.max(answersMin, value); hasAnswersMin = true; }
                        case "<" -> { answersMax = hasAnswersMax ? Math.min(answersMax, value - 1) : value - 1; hasAnswersMax = true; }
                        case "<=" -> { answersMax = hasAnswersMax ? Math.min(answersMax, value) : value; hasAnswersMax = true; }
                        default -> {
                            answersMin = Math.max(answersMin, value); hasAnswersMin = true;
                            answersMax = hasAnswersMax ? Math.min(answersMax, value) : value; hasAnswersMax = true;
                        }
                    }
                } else if (lower.equals("isaccepted:yes") || lower.equals("isaccepted:true")
                        || lower.equals("isaccepted:1")) {
                    acceptedOnly = true;
                } else if (lower.startsWith("isaccepted:")) {
                    // isaccepted:no consumes the token without filtering.
                    continue;
                } else {
                    keywordParts.add(lower);
                }
            }
        }
        return new ParsedSearch(tags, String.join(" ", keywordParts),
                hasScoreMin, scoreMin, hasScoreMax, scoreMax,
                hasAnswersMin, answersMin, hasAnswersMax, answersMax, acceptedOnly);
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
