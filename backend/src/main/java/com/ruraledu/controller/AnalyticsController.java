package com.ruraledu.controller;

import com.ruraledu.dto.TopicAnalysisDto;
import com.ruraledu.security.StudentPrincipal;
import com.ruraledu.service.TopicAnalysisService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/analytics")
public class AnalyticsController {

    private final TopicAnalysisService topicAnalysisService;

    public AnalyticsController(TopicAnalysisService topicAnalysisService) {
        this.topicAnalysisService = topicAnalysisService;
    }

    @GetMapping("/topics")
    public ResponseEntity<TopicAnalysisDto> getTopicAnalysis(
            @AuthenticationPrincipal StudentPrincipal principal) {
        return ResponseEntity.ok(topicAnalysisService.analyzeStudentTopics(principal.studentId()));
    }
}
