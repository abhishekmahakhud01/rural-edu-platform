package com.ruraledu.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.when;

import com.ruraledu.dto.DashboardResponse;
import com.ruraledu.entity.Lesson;
import com.ruraledu.entity.QuizAttempt;
import com.ruraledu.entity.Student;
import com.ruraledu.entity.Subject;
import com.ruraledu.exception.ApiException;
import com.ruraledu.repository.LessonRepository;
import com.ruraledu.repository.QuizAttemptRepository;
import com.ruraledu.repository.StudentBadgeRepository;
import com.ruraledu.repository.StudentRepository;
import com.ruraledu.repository.SubjectRepository;
import java.lang.reflect.Field;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;

@ExtendWith(MockitoExtension.class)
class DashboardServiceTest {

    @Mock
    private StudentRepository studentRepository;
    @Mock
    private SubjectRepository subjectRepository;
    @Mock
    private LessonRepository lessonRepository;
    @Mock
    private QuizAttemptRepository quizAttemptRepository;
    @Mock
    private StudentBadgeRepository studentBadgeRepository;

    private DashboardService dashboardService;

    @BeforeEach
    void setUp() {
        dashboardService = new DashboardService(
                studentRepository,
                subjectRepository,
                lessonRepository,
                quizAttemptRepository,
                studentBadgeRepository
        );
    }

    @Test
    void getDashboardAggregatesCompletedLessonsAndQuizProgress() throws Exception {
        Student student = new Student();
        setId(student, 1L);
        student.setFullName("Asha Devi");
        student.setEmail("asha@rural.edu");
        student.setGrade(7);
        student.setTotalPoints(65);
        student.setCurrentStreak(3);
        student.setLongestStreak(4);

        Subject math = new Subject();
        setId(math, 10L);
        math.setName("Mathematics");
        math.setIcon("calculator");

        Subject science = new Subject();
        setId(science, 11L);
        science.setName("Science");
        science.setIcon("flask");

        Lesson fractions = new Lesson();
        setId(fractions, 100L);
        fractions.setSubject(math);
        fractions.setGrade(7);
        fractions.setTitle("Fractions");
        fractions.setTopic("Fractions");

        Lesson decimals = new Lesson();
        setId(decimals, 101L);
        decimals.setSubject(math);
        decimals.setGrade(7);
        decimals.setTitle("Decimals");
        decimals.setTopic("Decimals");

        Lesson plants = new Lesson();
        setId(plants, 102L);
        plants.setSubject(science);
        plants.setGrade(7);
        plants.setTitle("Plant Nutrition");
        plants.setTopic("Biology");

        QuizAttempt attempt1 = new QuizAttempt();
        setId(attempt1, 1000L);
        attempt1.setStudent(student);
        attempt1.setLesson(fractions);
        attempt1.setScore(4);
        attempt1.setTotalQuestions(5);
        attempt1.setPointsEarned(40);

        QuizAttempt attempt2 = new QuizAttempt();
        setId(attempt2, 1001L);
        attempt2.setStudent(student);
        attempt2.setLesson(fractions);
        attempt2.setScore(5);
        attempt2.setTotalQuestions(5);
        attempt2.setPointsEarned(25);

        when(studentRepository.findById(1L)).thenReturn(Optional.of(student));
        when(subjectRepository.findAll()).thenReturn(List.of(science, math));
        when(lessonRepository.findByGradeOrderBySubjectIdAscOrderIndexAsc(7))
                .thenReturn(List.of(fractions, decimals, plants));
        when(quizAttemptRepository.findByStudentIdWithLessonAndSubjectOrderByCompletedAtDesc(1L))
                .thenReturn(List.of(attempt2, attempt1));
        when(studentBadgeRepository.countByStudentId(1L)).thenReturn(2L);

        DashboardResponse dashboard = dashboardService.getDashboard(1L);

        assertEquals("Asha Devi", dashboard.student().fullName());
        assertEquals(7, dashboard.student().grade());
        assertEquals(65, dashboard.student().totalPoints());
        assertEquals(3, dashboard.totalLessonsInGrade());
        assertEquals(1, dashboard.completedLessonsCount());
        assertEquals(33, dashboard.completionPercent());
        assertEquals(2, dashboard.quizzesTaken());
        assertEquals(90, dashboard.averageScorePercent());
        assertEquals(2L, dashboard.badgesEarnedCount());
        assertEquals(2, dashboard.subjectProgress().size());
        assertEquals("Mathematics", dashboard.subjectProgress().get(0).subjectName());
        assertEquals(1, dashboard.subjectProgress().get(0).completedLessons());
        assertEquals(2, dashboard.subjectProgress().get(0).totalLessons());
        assertEquals(2, dashboard.recentAttempts().size());
    }

    @Test
    void getDashboardThrowsNotFoundWhenStudentMissing() {
        when(studentRepository.findById(99L)).thenReturn(Optional.empty());

        ApiException ex = assertThrows(ApiException.class, () -> dashboardService.getDashboard(99L));
        assertEquals(HttpStatus.NOT_FOUND, ex.getStatus());
    }

    private static void setId(Object target, Long id) throws Exception {
        Field field = target.getClass().getDeclaredField("id");
        field.setAccessible(true);
        field.set(target, id);
    }
}
