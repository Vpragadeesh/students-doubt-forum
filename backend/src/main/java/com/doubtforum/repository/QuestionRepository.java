package com.doubtforum.repository;

import com.doubtforum.entity.Question;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface QuestionRepository extends JpaRepository<Question, Long> {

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
