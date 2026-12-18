package com.ruraledu.service;

import com.ruraledu.dto.LessonDetailDto;
import com.ruraledu.dto.LessonSummaryDto;
import com.ruraledu.dto.SubjectDto;
import com.ruraledu.entity.Lesson;
import com.ruraledu.entity.Subject;
import com.ruraledu.exception.ApiException;
import com.ruraledu.repository.LessonRepository;
import com.ruraledu.repository.QuizAttemptRepository;
import com.ruraledu.repository.SubjectRepository;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class LessonService {

    private final SubjectRepository subjectRepository;
    private final LessonRepository lessonRepository;
    private final QuizAttemptRepository quizAttemptRepository;

    public LessonService(
            SubjectRepository subjectRepository,
            LessonRepository lessonRepository,
            QuizAttemptRepository quizAttemptRepository) {
        this.subjectRepository = subjectRepository;
        this.lessonRepository = lessonRepository;
        this.quizAttemptRepository = quizAttemptRepository;
    }

    @Transactional(readOnly = true)
    public List<SubjectDto> listSubjects() {
        return subjectRepository.findAll().stream()
                .sorted(Comparator.comparing(Subject::getId))
                .map(SubjectDto::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<LessonSummaryDto> listLessons(Long studentId, Integer grade, Long subjectId) {
        if (grade == null || grade < 5 || grade > 10) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Class (grade) must be between 5 and 10.");
        }

        List<Lesson> lessons = subjectId != null
                ? lessonRepository.findByGradeAndSubjectIdWithSubject(grade, subjectId)
                : lessonRepository.findByGradeWithSubject(grade);

        Set<Long> completedIds = quizAttemptRepository.findCompletedLessonIdsByStudentId(studentId);

        return lessons.stream()
                .map(lesson -> LessonSummaryDto.from(lesson, completedIds.contains(lesson.getId())))
                .toList();
    }

    @Transactional(readOnly = true)
    public LessonDetailDto getLessonDetail(Long studentId, Long lessonId) {
        Lesson lesson = lessonRepository.findByIdWithSubject(lessonId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Lesson not found."));

        Set<Long> completedIds = quizAttemptRepository.findCompletedLessonIdsByStudentId(studentId);
        return LessonDetailDto.from(lesson, completedIds.contains(lesson.getId()));
    }
}
