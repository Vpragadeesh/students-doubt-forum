package com.doubtforum.service;

import com.doubtforum.dto.AnswerResponse;
import com.doubtforum.dto.QuestionResponse;
import com.doubtforum.dto.TopTagResponse;
import com.doubtforum.dto.UserProfileResponse;
import com.doubtforum.entity.Tag;
import com.doubtforum.entity.User;
import com.doubtforum.entity.UserRole;
import com.doubtforum.exception.ResourceNotFoundException;
import com.doubtforum.repository.AnswerRepository;
import com.doubtforum.repository.CommentRepository;
import com.doubtforum.repository.QuestionRepository;
import com.doubtforum.repository.UserRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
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
    private final QuestionService questionService;
    private final CommentRepository commentRepository;

    public UserService(UserRepository userRepository, QuestionRepository questionRepository,
                       AnswerRepository answerRepository, QuestionService questionService,
                       CommentRepository commentRepository) {
        this.userRepository = userRepository;
        this.questionRepository = questionRepository;
        this.answerRepository = answerRepository;
        this.questionService = questionService;
        this.commentRepository = commentRepository;
    }

    @Transactional(readOnly = true)
    public Page<UserProfileResponse> listUsers(String q, String sort, Pageable pageable) {
        return listUsers(q, sort, null, pageable);
    }

    @Transactional(readOnly = true)
    public Page<UserProfileResponse> listUsers(String q, String sort, String role, Pageable pageable) {
        String keyword = q == null ? "" : q.trim().toLowerCase(Locale.ROOT);
        String mode = "newest".equals(sort) ? "newest" : "reputation";
        String roleValue = "";
        if (role != null) {
            try {
                roleValue = UserRole.valueOf(role.trim().toUpperCase(Locale.ROOT)).name();
            } catch (IllegalArgumentException ignored) {
                roleValue = "";
            }
        }
        return userRepository.searchUsers(keyword, mode, roleValue, pageable)
                .map(this::toProfile);
    }

    @Transactional(readOnly = true)
    public UserProfileResponse getProfile(Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        return toProfile(user);
    }

    @Transactional(readOnly = true)
    public Page<QuestionResponse> recentQuestions(Long userId, Pageable pageable) {
        if (!userRepository.existsById(userId)) {
            throw new ResourceNotFoundException("User not found");
        }
        return questionRepository.findByAuthorIdOrderByCreatedAtDesc(userId, pageable)
                .map(question -> questionService.toResponse(question, null));
    }

    @Transactional(readOnly = true)
    public List<AnswerResponse> recentAnswers(Long userId) {
        if (!userRepository.existsById(userId)) {
            throw new ResourceNotFoundException("User not found");
        }
        return answerRepository.findByAuthorIdOrderByCreatedAtDesc(userId).stream()
                .limit(20)
                .map(answer -> AnswerResponse.from(answer, null,
                        commentRepository.findByAnswerIdOrderByCreatedAtAsc(answer.getId()).stream()
                                .map(com.doubtforum.dto.CommentResponse::from)
                                .toList()))
                .toList();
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
        return UserProfileResponse.from(user, questions, answers, accepted, badges, topTagsOf(user));
    }

    private List<TopTagResponse> topTagsOf(User user) {
        java.util.Map<String, Tag> tagBySlug = new java.util.HashMap<>();
        java.util.Map<String, Integer> counts = new java.util.HashMap<>();
        questionRepository.findByAuthorIdOrderByCreatedAtDesc(user.getId(), PageRequest.of(0, 1000))
                .getContent().forEach(question -> question.getTags().forEach(tag -> {
                    tagBySlug.put(tag.getSlug(), tag);
                    counts.merge(tag.getSlug(), 1, Integer::sum);
                }));
        answerRepository.findByAuthorIdOrderByCreatedAtDesc(user.getId())
                .forEach(answer -> answer.getQuestion().getTags().forEach(tag -> {
                    tagBySlug.put(tag.getSlug(), tag);
                    counts.merge(tag.getSlug(), 1, Integer::sum);
                }));
        return counts.entrySet().stream()
                .sorted(java.util.Map.Entry.<String, Integer>comparingByValue(java.util.Comparator.reverseOrder())
                        .thenComparing(java.util.Map.Entry::getKey))
                .limit(3)
                .map(entry -> new TopTagResponse(tagBySlug.get(entry.getKey()).getName(), entry.getKey()))
                .toList();
    }
}
