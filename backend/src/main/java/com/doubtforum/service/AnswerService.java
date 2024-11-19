package com.doubtforum.service;

import com.doubtforum.dto.AnswerRequest;
import com.doubtforum.dto.AnswerResponse;
import com.doubtforum.entity.Answer;
import com.doubtforum.entity.Question;
import com.doubtforum.entity.User;
import com.doubtforum.exception.FieldValidationException;
import com.doubtforum.exception.ForbiddenActionException;
import com.doubtforum.exception.ResourceNotFoundException;
import com.doubtforum.repository.AnswerRepository;
import com.doubtforum.repository.AnswerVoteRepository;
import com.doubtforum.repository.QuestionRepository;
import com.doubtforum.repository.UserRepository;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class AnswerService {

    private final AnswerRepository answerRepository;
    private final AnswerVoteRepository answerVoteRepository;
    private final QuestionRepository questionRepository;
    private final UserRepository userRepository;

    @PersistenceContext
    private EntityManager entityManager;

    public AnswerService(AnswerRepository answerRepository, AnswerVoteRepository answerVoteRepository,
                         QuestionRepository questionRepository, UserRepository userRepository) {
        this.answerRepository = answerRepository;
        this.answerVoteRepository = answerVoteRepository;
        this.questionRepository = questionRepository;
        this.userRepository = userRepository;
    }

    @Transactional
    public AnswerResponse createAnswer(Long questionId, Long authorId, AnswerRequest request) {
        Question question = questionRepository.findById(questionId)
                .orElseThrow(() -> new ResourceNotFoundException("Question not found"));
        User author = userRepository.findById(authorId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        Answer parent = null;
        if (request.parentAnswerId() != null) {
            parent = answerRepository.findById(request.parentAnswerId())
                    .orElseThrow(() -> new ResourceNotFoundException("Parent answer not found"));
            if (!parent.getQuestion().getId().equals(questionId)) {
                throw new FieldValidationException(Map.of(
                        "parentAnswerId", "Parent answer belongs to a different question"));
            }
            if (parent.getParentAnswer() != null) {
                throw new FieldValidationException(Map.of(
                        "parentAnswerId", "Replies can only be added to a top-level answer"));
            }
        }

        Answer answer = new Answer();
        answer.setBodyMd(request.bodyMd());
        answer.setQuestion(question);
        answer.setAuthor(author);
        answer.setParentAnswer(parent);
        Answer saved = answerRepository.save(answer);
        return AnswerResponse.from(saved, false, List.of());
    }

    @Transactional
    public AnswerResponse acceptAnswer(Long questionId, Long answerId, Long currentUserId) {
        // Pessimistic lock on the question row serializes concurrent accepts,
        // keeping the at-most-one accepted answer invariant.
        Question question = questionRepository.findByIdForUpdate(questionId)
                .orElseThrow(() -> new ResourceNotFoundException("Question not found"));
        if (!question.getAuthor().getId().equals(currentUserId)) {
            throw new ForbiddenActionException("Only the question author can accept an answer");
        }
        Answer answer = answerRepository.findById(answerId)
                .orElseThrow(() -> new ResourceNotFoundException("Answer not found"));
        if (!answer.getQuestion().getId().equals(questionId)) {
            throw new FieldValidationException(Map.of(
                    "answerId", "Answer belongs to a different question"));
        }
        if (answer.getParentAnswer() != null) {
            throw new FieldValidationException(Map.of(
                    "answerId", "Only a top-level answer can be accepted"));
        }
        if (answer.getAuthor().getId().equals(currentUserId)) {
            throw new ForbiddenActionException("You cannot accept your own answer");
        }

        var previous = answerRepository.findByQuestionIdAndIsAcceptedTrue(questionId);
        if (previous.isPresent() && previous.get().getId().equals(answerId)) {
            boolean upvoted = isUpvotedBy(answer, currentUserId);
            return AnswerResponse.from(answer, upvoted, List.of());
        }
        if (previous.isPresent()) {
            Answer previousAnswer = previous.get();
            previousAnswer.setAccepted(false);
            userRepository.adjustReputation(previousAnswer.getAuthor().getId(), -15);
        }
        answer.setAccepted(true);
        userRepository.adjustReputation(answer.getAuthor().getId(), 15);

        entityManager.flush();
        entityManager.clear();
        Answer reloaded = answerRepository.findById(answerId)
                .orElseThrow(() -> new ResourceNotFoundException("Answer not found"));
        boolean upvoted = isUpvotedBy(reloaded, currentUserId);
        return AnswerResponse.from(reloaded, upvoted, List.of());
    }

    @Transactional(readOnly = true)
    public List<AnswerResponse> getAnswerTree(Long questionId, Long currentUserIdOrNull) {
        if (!questionRepository.existsById(questionId)) {
            throw new ResourceNotFoundException("Question not found");
        }
        List<Answer> all = answerRepository.findByQuestionIdOrderByCreatedAtAsc(questionId);
        Map<Long, List<Answer>> repliesByParentId = new LinkedHashMap<>();
        List<Answer> topLevel = new ArrayList<>();
        for (Answer answer : all) {
            if (answer.getParentAnswer() == null) {
                topLevel.add(answer);
            } else {
                repliesByParentId.computeIfAbsent(answer.getParentAnswer().getId(), k -> new ArrayList<>())
                        .add(answer);
            }
        }
        List<AnswerResponse> result = new ArrayList<>();
        for (Answer top : topLevel) {
            List<AnswerResponse> replies = repliesByParentId.getOrDefault(top.getId(), List.of()).stream()
                    .map(reply -> AnswerResponse.from(reply, isUpvotedBy(reply, currentUserIdOrNull), List.of()))
                    .toList();
            result.add(AnswerResponse.from(top, isUpvotedBy(top, currentUserIdOrNull), replies));
        }
        return result;
    }

    private boolean isUpvotedBy(Answer answer, Long currentUserIdOrNull) {
        return currentUserIdOrNull != null
                && answerVoteRepository.existsByAnswerIdAndUserId(answer.getId(), currentUserIdOrNull);
    }
}
