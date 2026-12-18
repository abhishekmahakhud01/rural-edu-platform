package com.ruraledu.controller;

import com.ruraledu.dto.SubjectDto;
import com.ruraledu.service.LessonService;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/subjects")
public class SubjectController {

    private final LessonService lessonService;

    public SubjectController(LessonService lessonService) {
        this.lessonService = lessonService;
    }

    @GetMapping
    public ResponseEntity<List<SubjectDto>> listSubjects() {
        return ResponseEntity.ok(lessonService.listSubjects());
    }
}
