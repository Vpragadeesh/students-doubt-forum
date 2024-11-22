package com.doubtforum.repository;

import com.doubtforum.entity.Bookmark;
import com.doubtforum.entity.Question;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface BookmarkRepository extends JpaRepository<Bookmark, Long> {

    Optional<Bookmark> findByUserIdAndQuestionId(Long userId, Long questionId);

    boolean existsByUserIdAndQuestionId(Long userId, Long questionId);

    void deleteByUserIdAndQuestionId(Long userId, Long questionId);

    void deleteByQuestionId(Long questionId);

    @Query("select q from Bookmark b join b.question q where b.user.id = :userId order by b.createdAt desc")
    Page<Question> findBookmarkedQuestions(@Param("userId") Long userId, Pageable pageable);
}
