package com.ruraledu.controller;

import com.ruraledu.dto.CreateLessonRequest;
import com.ruraledu.dto.CreateQuestionRequest;
import com.ruraledu.dto.TeacherDashboardDto;
import com.ruraledu.dto.TeacherLessonDto;
import com.ruraledu.dto.TeacherQuestionDto;
import com.ruraledu.service.TeacherService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/teacher")
public class TeacherController {

    private final TeacherService teacherService;

    public TeacherController(TeacherService teacherService) {
        this.teacherService = teacherService;
    }

    @GetMapping("/dashboard")
    public ResponseEntity<TeacherDashboardDto> getDashboard(
            @RequestParam(required = false) Integer grade) {
        return ResponseEntity.ok(teacherService.getDashboard(grade));
    }

    @GetMapping("/lessons")
    public ResponseEntity<List<TeacherLessonDto>> listLessons(
            @RequestParam(required = false) Integer grade,
            @RequestParam(required = false) Long subjectId) {
        return ResponseEntity.ok(teacherService.listLessons(grade, subjectId));
    }

    @PostMapping("/lessons")
    public ResponseEntity<TeacherLessonDto> createLesson(
            @Valid @RequestBody CreateLessonRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(teacherService.createLesson(request));
    }

    @PostMapping("/lessons/{lessonId}/questions")
    public ResponseEntity<TeacherQuestionDto> addQuestion(
            @PathVariable Long lessonId,
            @Valid @RequestBody CreateQuestionRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(teacherService.addQuestionToLesson(lessonId, request));
    }
}
