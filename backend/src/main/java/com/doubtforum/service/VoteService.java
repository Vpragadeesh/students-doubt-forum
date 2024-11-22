package com.doubtforum.service;

import com.doubtforum.dto.AnswerResponse;
import com.doubtforum.dto.CommentResponse;
import com.doubtforum.dto.QuestionResponse;
import com.doubtforum.entity.Answer;
import com.doubtforum.entity.AnswerVote;
import com.doubtforum.entity.Question;
import com.doubtforum.entity.QuestionVote;
import com.doubtforum.entity.User;
import com.doubtforum.exception.FieldValidationException;
import com.doubtforum.exception.ForbiddenActionException;
import com.doubtforum.exception.ResourceNotFoundException;
import com.doubtforum.repository.AnswerRepository;
import com.doubtforum.repository.AnswerVoteRepository;
import com.doubtforum.repository.CommentRepository;
import com.doubtforum.repository.QuestionRepository;
import com.doubtforum.repository.QuestionVoteRepository;
import com.doubtforum.repository.UserRepository;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.Optional;

@Service
public class VoteService {

    private final AnswerRepository answerRepository;
    private final AnswerVoteRepository answerVoteRepository;
    private final QuestionRepository questionRepository;
    private final QuestionVoteRepository questionVoteRepository;
    private final UserRepository userRepository;
    private final CommentRepository commentRepository;
    private final QuestionService questionService;

    @PersistenceContext
    private EntityManager entityManager;

    public VoteService(AnswerRepository answerRepository, AnswerVoteRepository answerVoteRepository,
                       QuestionRepository questionRepository, QuestionVoteRepository questionVoteRepository,
                       UserRepository userRepository, CommentRepository commentRepository,
                       QuestionService questionService) {
        this.answerRepository = answerRepository;
        this.answerVoteRepository = answerVoteRepository;
        this.questionRepository = questionRepository;
        this.questionVoteRepository = questionVoteRepository;
        this.userRepository = userRepository;
        this.commentRepository = commentRepository;
        this.questionService = questionService;
    }

    /** Reputation an author gains from one vote of this value: up +5, down -2, none 0. */
    static int contribution(int value) {
        if (value == 1) {
            return 5;
        }
        if (value == -1) {
            return -2;
        }
        return 0;
    }

    static void validateVoteValue(Integer value) {
        if (value == null || (value != 1 && value != -1)) {
            throw new FieldValidationException(Map.of("value", "Vote must be 1 or -1"));
        }
    }

    @Transactional
    public AnswerResponse toggleUpvote(Long answerId, Long userId) {
        return voteOnAnswer(answerId, userId, 1);
    }

    @Transactional
    public AnswerResponse voteOnAnswer(Long answerId, Long userId, Integer value) {
        validateVoteValue(value);
        Answer answer = answerRepository.findById(answerId)
                .orElseThrow(() -> new ResourceNotFoundException("Answer not found"));
        if (answer.getAuthor().getId().equals(userId)) {
            throw new ForbiddenActionException("You cannot vote on your own answer");
        }
        User voter = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        Long authorId = answer.getAuthor().getId();

        Optional<AnswerVote> existing = answerVoteRepository.findByAnswerIdAndUserId(answerId, userId);
        if (existing.isPresent()) {
            int oldValue = existing.get().getValue();
            // Gate adjustments on the actual delete: a concurrent toggle-off
            // may have deleted the row first (count 0 here), and that
            // transaction already applied the single adjustment.
            int deleted = answerVoteRepository.removeVote(answerId, userId);
            if (deleted == 1) {
                int newValue = oldValue == value ? 0 : value;
                answerRepository.adjustUpvoteCount(answerId, newValue - oldValue);
                userRepository.adjustReputation(authorId, contribution(newValue) - contribution(oldValue));
                if (newValue != 0) {
                    AnswerVote vote = new AnswerVote();
                    vote.setAnswer(answer);
                    vote.setUser(voter);
                    vote.setValue(newValue);
                    answerVoteRepository.save(vote);
                }
            }
        } else {
            AnswerVote vote = new AnswerVote();
            vote.setAnswer(answer);
            vote.setUser(voter);
            vote.setValue(value);
            answerVoteRepository.save(vote);
            answerRepository.adjustUpvoteCount(answerId, value);
            userRepository.adjustReputation(authorId, contribution(value));
        }

        entityManager.flush();
        entityManager.clear();
        Answer reloaded = answerRepository.findById(answerId)
                .orElseThrow(() -> new ResourceNotFoundException("Answer not found"));
        Integer userVote = currentAnswerVote(reloaded.getId(), userId);
        List<CommentResponse> comments = commentRepository.findByAnswerIdOrderByCreatedAtAsc(reloaded.getId())
                .stream().map(CommentResponse::from).toList();
        return AnswerResponse.from(reloaded, userVote, comments);
    }

    @Transactional
    public QuestionResponse voteOnQuestion(Long questionId, Long userId, Integer value) {
        validateVoteValue(value);
        Question question = questionRepository.findById(questionId)
                .orElseThrow(() -> new ResourceNotFoundException("Question not found"));
        if (question.getAuthor().getId().equals(userId)) {
            throw new ForbiddenActionException("You cannot vote on your own question");
        }
        User voter = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        Long authorId = question.getAuthor().getId();

        Optional<QuestionVote> existing = questionVoteRepository.findByQuestionIdAndUserId(questionId, userId);
        if (existing.isPresent()) {
            int oldValue = existing.get().getValue();
            int deleted = questionVoteRepository.removeVote(questionId, userId);
            if (deleted == 1) {
                int newValue = oldValue == value ? 0 : value;
                questionRepository.adjustVoteScore(questionId, newValue - oldValue);
                userRepository.adjustReputation(authorId, contribution(newValue) - contribution(oldValue));
                if (newValue != 0) {
                    QuestionVote vote = new QuestionVote();
                    vote.setQuestion(question);
                    vote.setUser(voter);
                    vote.setValue(newValue);
                    questionVoteRepository.save(vote);
                }
            }
        } else {
            QuestionVote vote = new QuestionVote();
            vote.setQuestion(question);
            vote.setUser(voter);
            vote.setValue(value);
            questionVoteRepository.save(vote);
            questionRepository.adjustVoteScore(questionId, value);
            userRepository.adjustReputation(authorId, contribution(value));
        }

        entityManager.flush();
        entityManager.clear();
        Question reloaded = questionRepository.findById(questionId)
                .orElseThrow(() -> new ResourceNotFoundException("Question not found"));
        return questionService.toResponse(reloaded, userId);
    }

    private Integer currentAnswerVote(Long answerId, Long userId) {
        return answerVoteRepository.findByAnswerIdAndUserId(answerId, userId)
                .map(AnswerVote::getValue)
                .orElse(null);
    }
}
