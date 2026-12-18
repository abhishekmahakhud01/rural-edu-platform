package com.ruraledu.controller;

import com.ruraledu.dto.RewardsSummaryDto;
import com.ruraledu.security.StudentPrincipal;
import com.ruraledu.service.GamificationService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/rewards")
public class RewardController {

    private final GamificationService gamificationService;

    public RewardController(GamificationService gamificationService) {
        this.gamificationService = gamificationService;
    }

    @GetMapping
    public ResponseEntity<RewardsSummaryDto> getRewards(
            @AuthenticationPrincipal StudentPrincipal principal) {
        return ResponseEntity.ok(gamificationService.getRewardsSummary(principal.studentId()));
    }
}
