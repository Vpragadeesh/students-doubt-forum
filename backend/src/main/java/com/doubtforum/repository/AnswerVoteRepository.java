package com.doubtforum.repository;

import com.doubtforum.entity.AnswerVote;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface AnswerVoteRepository extends JpaRepository<AnswerVote, Long> {

    Optional<AnswerVote> findByAnswerIdAndUserId(Long answerId, Long userId);

    boolean existsByAnswerIdAndUserId(Long answerId, Long userId);

    void deleteByAnswerId(Long answerId);

    void deleteByAnswerQuestionId(Long questionId);
}
