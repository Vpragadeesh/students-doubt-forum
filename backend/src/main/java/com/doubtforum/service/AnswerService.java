package com.doubtforum.service;

import com.doubtforum.dto.AnswerRequest;
import com.doubtforum.dto.AnswerResponse;
import com.doubtforum.dto.CommentResponse;
import com.doubtforum.entity.Answer;
import com.doubtforum.entity.AnswerVote;
import com.doubtforum.entity.Question;
import com.doubtforum.entity.User;
import com.doubtforum.exception.FieldValidationException;
import com.doubtforum.exception.ForbiddenActionException;
import com.doubtforum.exception.ResourceNotFoundException;
import com.doubtforum.repository.AnswerRepository;
import com.doubtforum.repository.AnswerVoteRepository;
import com.doubtforum.repository.CommentRepository;
import com.doubtforum.repository.QuestionRepository;
import com.doubtforum.repository.UserRepository;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;

@Service
public class AnswerService {

    private final AnswerRepository answerRepository;
    private final AnswerVoteRepository answerVoteRepository;
    private final QuestionRepository questionRepository;
    private final UserRepository userRepository;
    private final CommentRepository commentRepository;

    @PersistenceContext
    private EntityManager entityManager;

    public AnswerService(AnswerRepository answerRepository, AnswerVoteRepository answerVoteRepository,
                         QuestionRepository questionRepository, UserRepository userRepository,
                         CommentRepository commentRepository) {
        this.answerRepository = answerRepository;
        this.answerVoteRepository = answerVoteRepository;
        this.questionRepository = questionRepository;
        this.userRepository = userRepository;
        this.commentRepository = commentRepository;
    }

    @Transactional
    public AnswerResponse createAnswer(Long questionId, Long authorId, AnswerRequest request) {
        Question question = questionRepository.findById(questionId)
                .orElseThrow(() -> new ResourceNotFoundException("Question not found"));
        User author = userRepository.findById(authorId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        Answer answer = new Answer();
        answer.setBodyMd(request.bodyMd());
        answer.setQuestion(question);
        answer.setAuthor(author);
        Answer saved = answerRepository.save(answer);
        return AnswerResponse.from(saved, null, List.of());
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
        if (answer.getAuthor().getId().equals(currentUserId)) {
            throw new ForbiddenActionException("You cannot accept your own answer");
        }

        var previous = answerRepository.findByQuestionIdAndIsAcceptedTrue(questionId);
        if (previous.isPresent() && previous.get().getId().equals(answerId)) {
            return AnswerResponse.from(answer, userVoteOf(answer.getId(), currentUserId),
                    commentsOf(answer.getId()));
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
        return AnswerResponse.from(reloaded, userVoteOf(reloaded.getId(), currentUserId),
                commentsOf(reloaded.getId()));
    }

    @Transactional(readOnly = true)
    public List<AnswerResponse> getAnswerTree(Long questionId, Long currentUserIdOrNull) {
        if (!questionRepository.existsById(questionId)) {
            throw new ResourceNotFoundException("Question not found");
        }
        // Stack Overflow-style ordering: accepted answer first, then by
        // score (trending), then oldest first for equal scores.
        return answerRepository.findByQuestionIdOrderByCreatedAtAsc(questionId).stream()
                .sorted(java.util.Comparator.comparing(Answer::isAccepted).reversed()
                        .thenComparing(java.util.Comparator.comparingInt(Answer::getUpvoteCount).reversed())
                        .thenComparing(Answer::getCreatedAt))
                .map(answer -> AnswerResponse.from(answer, userVoteOf(answer.getId(), currentUserIdOrNull),
                        commentsOf(answer.getId())))
                .toList();
    }

    private Integer userVoteOf(Long answerId, Long currentUserIdOrNull) {
        if (currentUserIdOrNull == null) {
            return null;
        }
        return answerVoteRepository.findByAnswerIdAndUserId(answerId, currentUserIdOrNull)
                .map(AnswerVote::getValue)
                .orElse(null);
    }

    private List<CommentResponse> commentsOf(Long answerId) {
        return commentRepository.findByAnswerIdOrderByCreatedAtAsc(answerId).stream()
                .map(CommentResponse::from)
                .toList();
    }
}
