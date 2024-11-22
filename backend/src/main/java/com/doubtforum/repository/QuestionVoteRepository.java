package com.doubtforum.repository;

import com.doubtforum.entity.QuestionVote;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface QuestionVoteRepository extends JpaRepository<QuestionVote, Long> {

    Optional<QuestionVote> findByQuestionIdAndUserId(Long questionId, Long userId);

    boolean existsByQuestionIdAndUserId(Long questionId, Long userId);

    @Modifying
    @Query("delete from QuestionVote v where v.question.id = :questionId and v.user.id = :userId")
    int removeVote(@Param("questionId") Long questionId, @Param("userId") Long userId);

    void deleteByQuestionId(Long questionId);
}
