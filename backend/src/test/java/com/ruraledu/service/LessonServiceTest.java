package com.ruraledu.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

import com.ruraledu.dto.LessonDetailDto;
import com.ruraledu.dto.LessonSummaryDto;
import com.ruraledu.dto.SubjectDto;
import com.ruraledu.entity.Lesson;
import com.ruraledu.entity.Subject;
import com.ruraledu.exception.ApiException;
import com.ruraledu.repository.LessonRepository;
import com.ruraledu.repository.QuizAttemptRepository;
import com.ruraledu.repository.SubjectRepository;
import java.lang.reflect.Field;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;

@ExtendWith(MockitoExtension.class)
class LessonServiceTest {

    @Mock
    private SubjectRepository subjectRepository;
    @Mock
    private LessonRepository lessonRepository;
    @Mock
    private QuizAttemptRepository quizAttemptRepository;

    private LessonService lessonService;

    @BeforeEach
    void setUp() {
        lessonService = new LessonService(subjectRepository, lessonRepository, quizAttemptRepository);
    }

    @Test
    void listSubjectsReturnsSortedSubjects() throws Exception {
        Subject science = new Subject();
        setId(science, 2L);
        science.setName("Science");
        Subject math = new Subject();
        setId(math, 1L);
        math.setName("Mathematics");

        when(subjectRepository.findAll()).thenReturn(List.of(science, math));

        List<SubjectDto> subjects = lessonService.listSubjects();
        assertEquals(2, subjects.size());
        assertEquals("Mathematics", subjects.get(0).name());
        assertEquals("Science", subjects.get(1).name());
    }

    @Test
    void listLessonsFiltersByGradeAndSubjectAndMarksCompletion() throws Exception {
        Subject math = new Subject();
        setId(math, 1L);
        math.setName("Mathematics");

        Lesson l1 = new Lesson();
        setId(l1, 10L);
        l1.setSubject(math);
        l1.setGrade(7);
        l1.setTitle("Fractions");
        l1.setTopic("Fractions");
        l1.setSummary("Summary 1");
        l1.setContent("Content 1");
        l1.setOrderIndex(1);

        Lesson l2 = new Lesson();
        setId(l2, 11L);
        l2.setSubject(math);
        l2.setGrade(7);
        l2.setTitle("Linear Equations");
        l2.setTopic("Linear Equations");
        l2.setSummary("Summary 2");
        l2.setContent("Content 2");
        l2.setOrderIndex(2);

        when(lessonRepository.findByGradeAndSubjectIdWithSubject(7, 1L)).thenReturn(List.of(l1, l2));
        when(quizAttemptRepository.findCompletedLessonIdsByStudentId(5L)).thenReturn(Set.of(10L));

        List<LessonSummaryDto> lessons = lessonService.listLessons(5L, 7, 1L);
        assertEquals(2, lessons.size());
        assertTrue(lessons.get(0).completed());
        assertFalse(lessons.get(1).completed());
    }

    @Test
    void listLessonsRejectsInvalidGrade() {
        ApiException ex = assertThrows(ApiException.class, () -> lessonService.listLessons(5L, 11, null));
        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatus());
    }

    @Test
    void getLessonDetailReturnsContentOrThrowsNotFound() throws Exception {
        Subject science = new Subject();
        setId(science, 2L);
        science.setName("Science");

        Lesson lesson = new Lesson();
        setId(lesson, 20L);
        lesson.setSubject(science);
        lesson.setGrade(8);
        lesson.setTitle("Force and Pressure");
        lesson.setTopic("Force & Motion");
        lesson.setSummary("Summary");
        lesson.setContent("Full lesson content");
        lesson.setOrderIndex(1);

        when(lessonRepository.findByIdWithSubject(20L)).thenReturn(Optional.of(lesson));
        when(quizAttemptRepository.findCompletedLessonIdsByStudentId(5L)).thenReturn(Set.of());

        LessonDetailDto detail = lessonService.getLessonDetail(5L, 20L);
        assertEquals("Force and Pressure", detail.title());
        assertEquals("Full lesson content", detail.content());
        assertFalse(detail.completed());

        when(lessonRepository.findByIdWithSubject(999L)).thenReturn(Optional.empty());
        ApiException notFound = assertThrows(ApiException.class, () -> lessonService.getLessonDetail(5L, 999L));
        assertEquals(HttpStatus.NOT_FOUND, notFound.getStatus());
    }

    private static void setId(Object target, Long id) throws Exception {
        Field field = target.getClass().getDeclaredField("id");
        field.setAccessible(true);
        field.set(target, id);
    }
}
