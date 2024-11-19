package com.doubtforum.repository;

import com.doubtforum.entity.AnswerVote;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface AnswerVoteRepository extends JpaRepository<AnswerVote, Long> {

    Optional<AnswerVote> findByAnswerIdAndUserId(Long answerId, Long userId);

    boolean existsByAnswerIdAndUserId(Long answerId, Long userId);

    /** Returns rows deleted (1 or 0) so concurrent toggle-offs decrement only once. */
    @Modifying
    @Query("delete from AnswerVote v where v.answer.id = :answerId and v.user.id = :userId")
    int removeVote(@Param("answerId") Long answerId, @Param("userId") Long userId);

    void deleteByAnswerId(Long answerId);

    void deleteByAnswerQuestionId(Long questionId);
}
