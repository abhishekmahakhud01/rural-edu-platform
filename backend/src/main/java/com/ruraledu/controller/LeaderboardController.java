package com.ruraledu.controller;

import com.ruraledu.dto.LeaderboardDto;
import com.ruraledu.security.StudentPrincipal;
import com.ruraledu.service.LeaderboardService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/leaderboard")
public class LeaderboardController {

    private final LeaderboardService leaderboardService;

    public LeaderboardController(LeaderboardService leaderboardService) {
        this.leaderboardService = leaderboardService;
    }

    @GetMapping
    public ResponseEntity<LeaderboardDto> getLeaderboard(
            @AuthenticationPrincipal StudentPrincipal principal,
            @RequestParam(required = false) Integer grade) {
        return ResponseEntity.ok(leaderboardService.getLeaderboard(principal.studentId(), grade));
    }
}
