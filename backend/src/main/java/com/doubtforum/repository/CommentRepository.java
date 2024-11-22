package com.doubtforum.repository;

import com.doubtforum.entity.Comment;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface CommentRepository extends JpaRepository<Comment, Long> {

    List<Comment> findByQuestionIdOrderByCreatedAtAsc(Long questionId);

    List<Comment> findByAnswerIdOrderByCreatedAtAsc(Long answerId);

    void deleteByQuestionId(Long questionId);

    void deleteByAnswerQuestionId(Long questionId);

    void deleteByAnswerId(Long answerId);
}
