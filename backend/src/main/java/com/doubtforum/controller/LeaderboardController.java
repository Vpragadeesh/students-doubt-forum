package com.doubtforum.controller;

import com.doubtforum.dto.LeaderboardEntryResponse;
import com.doubtforum.service.LeaderboardService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/leaderboard")
public class LeaderboardController {

    private final LeaderboardService leaderboardService;

    public LeaderboardController(LeaderboardService leaderboardService) {
        this.leaderboardService = leaderboardService;
    }

    @GetMapping
    public List<LeaderboardEntryResponse> top(
            @RequestParam(defaultValue = "10") int limit) {
        return leaderboardService.getTop(limit);
    }
}
