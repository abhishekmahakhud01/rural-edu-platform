package com.ruraledu.controller;

import com.ruraledu.dto.LearningHistoryDto;
import com.ruraledu.dto.QuizResultDto;
import com.ruraledu.security.StudentPrincipal;
import com.ruraledu.service.ProgressService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/progress")
public class ProgressController {

    private final ProgressService progressService;

    public ProgressController(ProgressService progressService) {
        this.progressService = progressService;
    }

    @GetMapping
    public ResponseEntity<LearningHistoryDto> getLearningHistory(
            @AuthenticationPrincipal StudentPrincipal principal) {
        return ResponseEntity.ok(progressService.getLearningHistory(principal.studentId()));
    }

    @GetMapping("/attempts/{attemptId}")
    public ResponseEntity<QuizResultDto> getAttemptDetails(
            @AuthenticationPrincipal StudentPrincipal principal,
            @PathVariable Long attemptId) {
        return ResponseEntity.ok(progressService.getAttemptDetails(principal.studentId(), attemptId));
    }
}
