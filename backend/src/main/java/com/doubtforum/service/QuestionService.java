package com.doubtforum.service;

import com.doubtforum.dto.AnswerResponse;
import com.doubtforum.dto.QuestionRequest;
import com.doubtforum.dto.QuestionResponse;
import com.doubtforum.entity.Answer;
import com.doubtforum.entity.Question;
import com.doubtforum.entity.Tag;
import com.doubtforum.entity.User;
import com.doubtforum.exception.ForbiddenActionException;
import com.doubtforum.exception.ResourceNotFoundException;
import com.doubtforum.repository.AnswerRepository;
import com.doubtforum.repository.AnswerVoteRepository;
import com.doubtforum.repository.QuestionRepository;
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
    private final AnswerService answerService;

    public QuestionService(QuestionRepository questionRepository, UserRepository userRepository,
                           TagService tagService, AnswerRepository answerRepository,
                           AnswerVoteRepository answerVoteRepository, AnswerService answerService) {
        this.questionRepository = questionRepository;
        this.userRepository = userRepository;
        this.tagService = tagService;
        this.answerRepository = answerRepository;
        this.answerVoteRepository = answerVoteRepository;
        this.answerService = answerService;
    }

    @Transactional(readOnly = true)
    public Page<QuestionResponse> listQuestions(List<String> tagSlugs, String q, Pageable pageable) {
        List<String> tags = tagSlugs == null ? List.of() : tagSlugs;
        String keyword = q == null ? "" : q.trim().toLowerCase(Locale.ROOT);
        return questionRepository.findFiltered(tags, tags.size(), keyword, pageable)
                .map(this::toResponse);
    }

    @Transactional(readOnly = true)
    public QuestionResponse getQuestion(Long id) {
        return toResponse(findQuestion(id));
    }

    @Transactional(readOnly = true)
    public QuestionResponse getQuestionDetail(Long id, Long currentUserIdOrNull) {
        Question question = findQuestion(id);
        List<AnswerResponse> answers = answerService.getAnswerTree(id, currentUserIdOrNull);
        return toResponse(question, answers);
    }

    @Transactional
    public QuestionResponse createQuestion(Long authorId, QuestionRequest request) {
        Question question = new Question();
        question.setTitle(request.title().trim());
        question.setBodyMd(request.bodyMd());
        question.setAuthor(findUser(authorId));
        question.getTags().addAll(tagService.getOrCreateByNames(request.tags()));
        return toResponse(questionRepository.save(question));
    }

    @Transactional
    public QuestionResponse updateQuestion(Long id, Long authorId, QuestionRequest request) {
        Question question = findQuestion(id);
        requireAuthor(question, authorId);
        question.setTitle(request.title().trim());
        question.setBodyMd(request.bodyMd());
        List<Tag> tags = tagService.getOrCreateByNames(request.tags());
        question.getTags().clear();
        question.getTags().addAll(new LinkedHashSet<>(tags));
        return toResponse(question);
    }

    @Transactional
    public void deleteQuestion(Long id, Long authorId) {
        Question question = findQuestion(id);
        requireAuthor(question, authorId);
        // Remove dependent rows first so the FK constraints do not block
        // deletion. Tags themselves are shared rows and are kept.
        answerVoteRepository.deleteByAnswerQuestionId(id);
        answerRepository.deleteByQuestionId(id);
        questionRepository.delete(question);
    }

    public Question findQuestion(Long id) {
        return questionRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Question not found"));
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

    private QuestionResponse toResponse(Question question) {
        return toResponse(question, List.of());
    }

    private QuestionResponse toResponse(Question question, List<AnswerResponse> answers) {
        long answerCount = answerRepository.countByQuestionId(question.getId());
        Long acceptedAnswerId = answerRepository.findByQuestionIdAndIsAcceptedTrue(question.getId())
                .map(Answer::getId)
                .orElse(null);
        return QuestionResponse.from(question, answerCount, acceptedAnswerId, answers);
    }
}
