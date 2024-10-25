package com.doubtforum.repository;

import com.doubtforum.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {

    Optional<User> findByEmail(String email);

    @Modifying
    @Query("update User u set u.reputation = u.reputation + :delta where u.id = :id")
    int adjustReputation(@Param("id") Long id, @Param("delta") int delta);
}
