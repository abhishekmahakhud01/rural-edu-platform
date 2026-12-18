package com.ruraledu.controller;

import com.ruraledu.dto.AiPracticeQuizDto;
import com.ruraledu.dto.AiPracticeRequest;
import com.ruraledu.dto.AiPracticeResultDto;
import com.ruraledu.dto.SubmitQuizRequest;
import com.ruraledu.security.StudentPrincipal;
import com.ruraledu.service.AiPracticeService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/ai/practice")
public class AiPracticeController {

    private final AiPracticeService aiPracticeService;

    public AiPracticeController(AiPracticeService aiPracticeService) {
        this.aiPracticeService = aiPracticeService;
    }

    @PostMapping("/generate")
    public ResponseEntity<AiPracticeQuizDto> generatePractice(
            @AuthenticationPrincipal StudentPrincipal principal,
            @Valid @RequestBody(required = false) AiPracticeRequest request) {
        AiPracticeRequest safeRequest = request != null ? request : new AiPracticeRequest(null, null);
        return ResponseEntity.ok(aiPracticeService.generatePractice(principal.studentId(), safeRequest));
    }

    @PostMapping("/{sessionId}/submit")
    public ResponseEntity<AiPracticeResultDto> submitPractice(
            @AuthenticationPrincipal StudentPrincipal principal,
            @PathVariable Long sessionId,
            @Valid @RequestBody SubmitQuizRequest request) {
        return ResponseEntity.ok(aiPracticeService.submitPractice(principal.studentId(), sessionId, request));
    }
}
