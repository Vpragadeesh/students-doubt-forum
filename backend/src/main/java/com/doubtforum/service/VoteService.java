package com.doubtforum.service;

import com.doubtforum.dto.AnswerResponse;
import com.doubtforum.entity.Answer;
import com.doubtforum.entity.AnswerVote;
import com.doubtforum.entity.User;
import com.doubtforum.exception.ForbiddenActionException;
import com.doubtforum.exception.ResourceNotFoundException;
import com.doubtforum.repository.AnswerRepository;
import com.doubtforum.repository.AnswerVoteRepository;
import com.doubtforum.repository.UserRepository;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Service
public class VoteService {

    private final AnswerRepository answerRepository;
    private final AnswerVoteRepository answerVoteRepository;
    private final UserRepository userRepository;

    @PersistenceContext
    private EntityManager entityManager;

    public VoteService(AnswerRepository answerRepository, AnswerVoteRepository answerVoteRepository,
                       UserRepository userRepository) {
        this.answerRepository = answerRepository;
        this.answerVoteRepository = answerVoteRepository;
        this.userRepository = userRepository;
    }

    @Transactional
    public AnswerResponse toggleUpvote(Long answerId, Long userId) {
        Answer answer = answerRepository.findById(answerId)
                .orElseThrow(() -> new ResourceNotFoundException("Answer not found"));
        if (answer.getAuthor().getId().equals(userId)) {
            throw new ForbiddenActionException("You cannot upvote your own answer");
        }
        User voter = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        Long authorId = answer.getAuthor().getId();

        Optional<AnswerVote> existing = answerVoteRepository.findByAnswerIdAndUserId(answerId, userId);
        if (existing.isPresent()) {
            // Gate the decrement on the actual delete: a concurrent toggle-off
            // may have deleted the row first (count 0 here), in which case that
            // transaction already applied the single decrement.
            int deleted = answerVoteRepository.removeVote(answerId, userId);
            if (deleted == 1) {
                answerRepository.adjustUpvoteCount(answerId, -1);
                userRepository.adjustReputation(authorId, -5);
            }
        } else {
            AnswerVote vote = new AnswerVote();
            vote.setAnswer(answer);
            vote.setUser(voter);
            answerVoteRepository.save(vote);
            answerRepository.adjustUpvoteCount(answerId, 1);
            userRepository.adjustReputation(authorId, 5);
        }

        entityManager.flush();
        entityManager.clear();
        Answer reloaded = answerRepository.findById(answerId)
                .orElseThrow(() -> new ResourceNotFoundException("Answer not found"));
        boolean upvotedByMe = answerVoteRepository.existsByAnswerIdAndUserId(answerId, userId);
        return AnswerResponse.from(reloaded, upvotedByMe, List.of());
    }
}
