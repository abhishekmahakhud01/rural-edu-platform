package com.ruraledu.controller;

import com.ruraledu.dto.LessonDetailDto;
import com.ruraledu.dto.LessonSummaryDto;
import com.ruraledu.security.StudentPrincipal;
import com.ruraledu.service.LessonService;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/lessons")
public class LessonController {

    private final LessonService lessonService;

    public LessonController(LessonService lessonService) {
        this.lessonService = lessonService;
    }

    @GetMapping
    public ResponseEntity<List<LessonSummaryDto>> listLessons(
            @AuthenticationPrincipal StudentPrincipal principal,
            @RequestParam(required = false) Integer grade,
            @RequestParam(required = false) Long subjectId) {
        Integer targetGrade = grade != null ? grade : principal.grade();
        return ResponseEntity.ok(lessonService.listLessons(principal.studentId(), targetGrade, subjectId));
    }

    @GetMapping("/{lessonId}")
    public ResponseEntity<LessonDetailDto> getLessonDetail(
            @AuthenticationPrincipal StudentPrincipal principal,
            @PathVariable Long lessonId) {
        return ResponseEntity.ok(lessonService.getLessonDetail(principal.studentId(), lessonId));
    }
}
