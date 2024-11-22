package com.doubtforum.service;

import com.doubtforum.dto.UserProfileResponse;
import com.doubtforum.entity.User;
import com.doubtforum.exception.ResourceNotFoundException;
import com.doubtforum.repository.AnswerRepository;
import com.doubtforum.repository.QuestionRepository;
import com.doubtforum.repository.UserRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

@Service
public class UserService {

    private final UserRepository userRepository;
    private final QuestionRepository questionRepository;
    private final AnswerRepository answerRepository;

    public UserService(UserRepository userRepository, QuestionRepository questionRepository,
                       AnswerRepository answerRepository) {
        this.userRepository = userRepository;
        this.questionRepository = questionRepository;
        this.answerRepository = answerRepository;
    }

    @Transactional(readOnly = true)
    public Page<UserProfileResponse> listUsers(String q, String sort, Pageable pageable) {
        String keyword = q == null ? "" : q.trim().toLowerCase(Locale.ROOT);
        String mode = "newest".equals(sort) ? "newest" : "reputation";
        return userRepository.searchUsers(keyword, mode, pageable)
                .map(this::toProfile);
    }

    @Transactional(readOnly = true)
    public UserProfileResponse getProfile(Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        return toProfile(user);
    }

    static List<String> badgesFor(long questionCount, long answerCount, long acceptedCount, int reputation) {
        List<String> badges = new ArrayList<>();
        if (questionCount >= 1) {
            badges.add("First Steps");
        }
        if (answerCount >= 1) {
            badges.add("Helper");
        }
        if (acceptedCount >= 1) {
            badges.add("Problem Solver");
        }
        if (questionCount >= 5) {
            badges.add("Bookworm");
        }
        if (answerCount >= 10) {
            badges.add("Prolific");
        }
        if (reputation >= 50) {
            badges.add("Rising Star");
        }
        if (reputation >= 100) {
            badges.add("Top Contributor");
        }
        return badges;
    }

    private UserProfileResponse toProfile(User user) {
        long questions = questionRepository.countByAuthorId(user.getId());
        long answers = answerRepository.countByAuthorId(user.getId());
        long accepted = answerRepository.countByAuthorIdAndIsAcceptedTrue(user.getId());
        List<String> badges = badgesFor(questions, answers, accepted, user.getReputation());
        return UserProfileResponse.from(user, questions, answers, accepted, badges);
    }
}
