package com.doubtforum.repository;

import com.doubtforum.entity.Question;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface QuestionRepository extends JpaRepository<Question, Long> {

    /** Locks the question row so concurrent accepts serialize per question. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select q from Question q where q.id = :id")
    Optional<Question> findByIdForUpdate(@Param("id") Long id);

    @Modifying
    @Query("update Question q set q.voteScore = q.voteScore + :delta where q.id = :id")
    int adjustVoteScore(@Param("id") Long id, @Param("delta") int delta);

    long countByAuthorId(Long authorId);

    Optional<Question> findByTitle(String title);

    Page<Question> findByAuthorIdOrderByCreatedAtDesc(Long authorId, Pageable pageable);

    @Query("select count(q) from Question q join q.tags t where t.id = :tagId")
    long countByTagId(@Param("tagId") Long tagId);

    @Query("select count(q) from Question q join q.tags t where t.id = :tagId and q.createdAt >= :since")
    long countByTagIdSince(@Param("tagId") Long tagId, @Param("since") java.time.Instant since);

    @Query(value = """
            select distinct q from Question q
            left join q.tags t
            where (:tagCount = 0 or t.slug in :tags)
              and (:q = '' or lower(q.title) like concat('%', :q, '%')
                   or lower(q.bodyMd) like concat('%', :q, '%'))
              and (:course = '' or lower(q.courseCode) = :course)
              and (:semester = '' or lower(q.semester) = :semester)
              and (:hasScoreMin = false or q.voteScore >= :scoreMin)
              and (:hasScoreMax = false or q.voteScore <= :scoreMax)
              and (:hasAnswersMin = false
                   or (select count(a) from Answer a where a.question = q) >= :answersMin)
              and (:hasAnswersMax = false
                   or (select count(a) from Answer a where a.question = q) <= :answersMax)
              and (:acceptedOnly = false
                   or exists (select 1 from Answer a where a.question = q and a.isAccepted = true))
              and (:unanswered = false
                   or not exists (select 1 from Answer a where a.question = q))
            """,
            countQuery = """
            select count(distinct q) from Question q
            left join q.tags t
            where (:tagCount = 0 or t.slug in :tags)
              and (:q = '' or lower(q.title) like concat('%', :q, '%')
                   or lower(q.bodyMd) like concat('%', :q, '%'))
              and (:course = '' or lower(q.courseCode) = :course)
              and (:semester = '' or lower(q.semester) = :semester)
              and (:hasScoreMin = false or q.voteScore >= :scoreMin)
              and (:hasScoreMax = false or q.voteScore <= :scoreMax)
              and (:hasAnswersMin = false
                   or (select count(a) from Answer a where a.question = q) >= :answersMin)
              and (:hasAnswersMax = false
                   or (select count(a) from Answer a where a.question = q) <= :answersMax)
              and (:acceptedOnly = false
                   or exists (select 1 from Answer a where a.question = q and a.isAccepted = true))
              and (:unanswered = false
                   or not exists (select 1 from Answer a where a.question = q))
            """)
    Page<Question> findFiltered(@Param("tags") List<String> tags,
                                @Param("tagCount") int tagCount,
                                @Param("q") String q,
                                @Param("course") String course,
                                @Param("semester") String semester,
                                @Param("unanswered") boolean unanswered,
                                @Param("hasScoreMin") boolean hasScoreMin,
                                @Param("scoreMin") int scoreMin,
                                @Param("hasScoreMax") boolean hasScoreMax,
                                @Param("scoreMax") int scoreMax,
                                @Param("hasAnswersMin") boolean hasAnswersMin,
                                @Param("answersMin") int answersMin,
                                @Param("hasAnswersMax") boolean hasAnswersMax,
                                @Param("answersMax") int answersMax,
                                @Param("acceptedOnly") boolean acceptedOnly,
                                Pageable pageable);
}
