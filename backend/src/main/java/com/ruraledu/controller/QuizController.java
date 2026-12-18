package com.ruraledu.controller;

import com.ruraledu.dto.QuizDto;
import com.ruraledu.dto.QuizResultDto;
import com.ruraledu.dto.SubmitQuizRequest;
import com.ruraledu.security.StudentPrincipal;
import com.ruraledu.service.QuizService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/lessons/{lessonId}/quiz")
public class QuizController {

    private final QuizService quizService;

    public QuizController(QuizService quizService) {
        this.quizService = quizService;
    }

    @GetMapping
    public ResponseEntity<QuizDto> getQuiz(@PathVariable Long lessonId) {
        return ResponseEntity.ok(quizService.getQuizForLesson(lessonId));
    }

    @PostMapping("/submit")
    public ResponseEntity<QuizResultDto> submitQuiz(
            @AuthenticationPrincipal StudentPrincipal principal,
            @PathVariable Long lessonId,
            @Valid @RequestBody SubmitQuizRequest request) {
        return ResponseEntity.ok(quizService.submitQuiz(principal.studentId(), lessonId, request));
    }
}
