package com.doubtforum.repository;

import com.doubtforum.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import org.springframework.data.domain.Pageable;

import java.util.List;
import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {

    Optional<User> findByEmail(String email);

    @Query("select u from User u order by u.reputation desc, u.name asc")
    List<User> findTopUsers(Pageable pageable);

    @Query(value = """
            select u from User u
            where (:q = '' or lower(u.name) like concat('%', :q, '%'))
              and (:role = '' or str(u.role) = :role)
            order by case when :mode = 'newest' then u.createdAt end desc,
                     u.reputation desc, u.name asc
            """,
            countQuery = """
            select count(u) from User u
            where (:q = '' or lower(u.name) like concat('%', :q, '%'))
              and (:role = '' or str(u.role) = :role)
            """)
    org.springframework.data.domain.Page<User> searchUsers(@Param("q") String q,
                                                           @Param("mode") String mode,
                                                           @Param("role") String role,
                                                           Pageable pageable);

    @Modifying
    @Query("update User u set u.reputation = u.reputation + :delta where u.id = :id")
    int adjustReputation(@Param("id") Long id, @Param("delta") int delta);
}
