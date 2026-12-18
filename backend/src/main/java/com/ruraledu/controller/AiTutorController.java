package com.ruraledu.controller;

import com.ruraledu.dto.TutorRequest;
import com.ruraledu.dto.TutorResponse;
import com.ruraledu.security.StudentPrincipal;
import com.ruraledu.service.AiTutorService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/ai")
public class AiTutorController {

    private final AiTutorService aiTutorService;

    public AiTutorController(AiTutorService aiTutorService) {
        this.aiTutorService = aiTutorService;
    }

    @PostMapping("/tutor")
    public ResponseEntity<TutorResponse> askTutor(
            @AuthenticationPrincipal StudentPrincipal principal,
            @Valid @RequestBody(required = false) TutorRequest request) {
        TutorRequest safeRequest = request != null ? request : new TutorRequest(null, null);
        return ResponseEntity.ok(aiTutorService.askTutor(principal.studentId(), safeRequest));
    }
}
