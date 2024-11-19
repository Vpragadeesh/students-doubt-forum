package com.doubtforum.repository;

import com.doubtforum.entity.Question;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface QuestionRepository extends JpaRepository<Question, Long> {

    /** Locks the question row so concurrent accepts serialize per question. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select q from Question q where q.id = :id")
    Optional<Question> findByIdForUpdate(@Param("id") Long id);

    @Query(value = """
            select distinct q from Question q
            left join q.tags t
            where (:tagCount = 0 or t.slug in :tags)
              and (:q = '' or lower(q.title) like concat('%', :q, '%')
                   or lower(q.bodyMd) like concat('%', :q, '%'))
            """,
            countQuery = """
            select count(distinct q) from Question q
            left join q.tags t
            where (:tagCount = 0 or t.slug in :tags)
              and (:q = '' or lower(q.title) like concat('%', :q, '%')
                   or lower(q.bodyMd) like concat('%', :q, '%'))
            """)
    Page<Question> findFiltered(@Param("tags") List<String> tags,
                                @Param("tagCount") int tagCount,
                                @Param("q") String q,
                                Pageable pageable);
}
