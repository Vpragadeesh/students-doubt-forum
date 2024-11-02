package com.doubtforum.repository;

import com.doubtforum.entity.Answer;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface AnswerRepository extends JpaRepository<Answer, Long> {

    List<Answer> findByQuestionIdAndParentAnswerIsNullOrderByCreatedAtAsc(Long questionId);

    List<Answer> findByParentAnswerIdOrderByCreatedAtAsc(Long parentAnswerId);

    List<Answer> findByQuestionId(Long questionId);

    List<Answer> findByQuestionIdOrderByCreatedAtAsc(Long questionId);

    long countByQuestionId(Long questionId);

    Optional<Answer> findByQuestionIdAndIsAcceptedTrue(Long questionId);

    long countByAuthorIdAndIsAcceptedTrue(Long authorId);

    void deleteByQuestionId(Long questionId);

    @Modifying
    @Query("update Answer a set a.upvoteCount = a.upvoteCount + :delta where a.id = :id")
    int adjustUpvoteCount(@Param("id") Long id, @Param("delta") int delta);
}
