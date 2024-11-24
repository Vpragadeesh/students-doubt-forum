package com.doubtforum.service;

import com.doubtforum.dto.LeaderboardEntryResponse;
import com.doubtforum.entity.User;
import com.doubtforum.repository.AnswerRepository;
import com.doubtforum.repository.UserRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

@Service
public class LeaderboardService {

    private final UserRepository userRepository;
    private final AnswerRepository answerRepository;

    public LeaderboardService(UserRepository userRepository, AnswerRepository answerRepository) {
        this.userRepository = userRepository;
        this.answerRepository = answerRepository;
    }

    @Transactional(readOnly = true)
    public List<LeaderboardEntryResponse> getTop(int limit) {
        int capped = Math.max(1, Math.min(limit, 100));
        List<User> users = userRepository.findTopUsers(PageRequest.of(0, capped));
        List<LeaderboardEntryResponse> result = new ArrayList<>();
        int rank = 1;
        for (User user : users) {
            long accepted = answerRepository.countByAuthorIdAndIsAcceptedTrue(user.getId());
            result.add(new LeaderboardEntryResponse(user.getId(), rank++, user.getName(), user.getReputation(), accepted));
        }
        return result;
    }
}
