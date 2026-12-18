package com.ruraledu.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

import com.ruraledu.dto.LearningHistoryDto;
import com.ruraledu.dto.QuizResultDto;
import com.ruraledu.entity.Answer;
import com.ruraledu.entity.Lesson;
import com.ruraledu.entity.Question;
import com.ruraledu.entity.QuizAttempt;
import com.ruraledu.entity.Subject;
import com.ruraledu.exception.ApiException;
import com.ruraledu.repository.AnswerRepository;
import com.ruraledu.repository.QuizAttemptRepository;
import java.lang.reflect.Field;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;

@ExtendWith(MockitoExtension.class)
class ProgressServiceTest {

    @Mock
    private QuizAttemptRepository quizAttemptRepository;
    @Mock
    private AnswerRepository answerRepository;

    private ProgressService progressService;

    @BeforeEach
    void setUp() {
        progressService = new ProgressService(quizAttemptRepository, answerRepository);
    }

    @Test
    void getLearningHistorySummarizesAttemptsAndDistinctLessons() throws Exception {
        Lesson fractions = buildLesson(10L, "Operations on Fractions & Decimals");
        Lesson equations = buildLesson(11L, "Simple Linear Equations");

        QuizAttempt a1 = buildAttempt(101L, fractions, 2, 3, "2026-12-17T11:00:00Z");
        QuizAttempt a2 = buildAttempt(102L, fractions, 3, 3, "2026-12-17T12:00:00Z");
        QuizAttempt a3 = buildAttempt(103L, equations, 3, 3, "2026-12-17T12:30:00Z");

        when(quizAttemptRepository.findByStudentIdWithLessonAndSubjectOrderByCompletedAtDesc(1L))
                .thenReturn(List.of(a3, a2, a1));

        LearningHistoryDto history = progressService.getLearningHistory(1L);

        assertEquals(3, history.totalAttempts());
        assertEquals(2, history.completedLessonsCount());
        assertEquals(89, history.averageScorePercent());
        assertEquals(3, history.attempts().size());
        assertEquals(103L, history.attempts().get(0).attemptId());
        assertEquals(100, history.attempts().get(0).scorePercent());
    }

    @Test
    void getAttemptDetailsReturnsSavedAnswersOrNotFoundForOtherStudent() throws Exception {
        Lesson fractions = buildLesson(10L, "Operations on Fractions & Decimals");
        QuizAttempt attempt = buildAttempt(101L, fractions, 2, 3, "2026-12-17T11:00:00Z");

        Question q1 = buildQuestion(1L, "Q1?", "B", "Explanation 1");
        Question q2 = buildQuestion(2L, "Q2?", "C", "Explanation 2");

        Answer ans1 = new Answer();
        ans1.setAttempt(attempt);
        ans1.setQuestion(q1);
        ans1.setSelectedOption("B");
        ans1.setIsCorrect(true);

        Answer ans2 = new Answer();
        ans2.setAttempt(attempt);
        ans2.setQuestion(q2);
        ans2.setSelectedOption("A");
        ans2.setIsCorrect(false);

        when(quizAttemptRepository.findByIdAndStudentIdWithLessonAndSubject(101L, 1L))
                .thenReturn(Optional.of(attempt));
        when(answerRepository.findByAttemptIdWithQuestionOrderByQuestionIdAsc(101L))
                .thenReturn(List.of(ans1, ans2));

        QuizResultDto detail = progressService.getAttemptDetails(1L, 101L);
        assertEquals(101L, detail.attemptId());
        assertEquals(2, detail.results().size());
        assertTrue(detail.results().get(0).correct());
        assertFalse(detail.results().get(1).correct());
        assertEquals("A", detail.results().get(1).selectedOption());
        assertEquals("C", detail.results().get(1).correctOption());

        when(quizAttemptRepository.findByIdAndStudentIdWithLessonAndSubject(101L, 99L))
                .thenReturn(Optional.empty());
        ApiException ex = assertThrows(ApiException.class, () -> progressService.getAttemptDetails(99L, 101L));
        assertEquals(HttpStatus.NOT_FOUND, ex.getStatus());
    }

    private Lesson buildLesson(Long id, String title) throws Exception {
        Subject math = new Subject();
        setField(math, "id", 1L);
        math.setName("Mathematics");

        Lesson lesson = new Lesson();
        setField(lesson, "id", id);
        lesson.setSubject(math);
        lesson.setGrade(7);
        lesson.setTitle(title);
        lesson.setTopic("Fractions");
        return lesson;
    }

    private QuizAttempt buildAttempt(Long id, Lesson lesson, int score, int total, String ts) throws Exception {
        QuizAttempt attempt = new QuizAttempt();
        setField(attempt, "id", id);
        attempt.setLesson(lesson);
        attempt.setScore(score);
        attempt.setTotalQuestions(total);
        attempt.setPointsEarned(0);
        setField(attempt, "completedAt", Instant.parse(ts));
        return attempt;
    }

    private Question buildQuestion(Long id, String text, String correct, String explanation) throws Exception {
        Question q = new Question();
        setField(q, "id", id);
        q.setQuestionText(text);
        q.setCorrectOption(correct);
        q.setExplanation(explanation);
        return q;
    }

    private static void setField(Object target, String fieldName, Object value) throws Exception {
        Field field = target.getClass().getDeclaredField(fieldName);
        field.setAccessible(true);
        field.set(target, value);
    }
}
