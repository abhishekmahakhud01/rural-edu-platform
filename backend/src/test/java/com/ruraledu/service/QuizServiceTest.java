package com.ruraledu.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.ruraledu.dto.BadgeDto;
import com.ruraledu.dto.QuizDto;
import com.ruraledu.dto.QuizResultDto;
import com.ruraledu.dto.SubmitQuizRequest;
import com.ruraledu.dto.SubmitQuizRequest.AnswerSubmission;
import com.ruraledu.entity.Answer;
import com.ruraledu.entity.Lesson;
import com.ruraledu.entity.Question;
import com.ruraledu.entity.QuizAttempt;
import com.ruraledu.entity.Student;
import com.ruraledu.entity.Subject;
import com.ruraledu.exception.ApiException;
import com.ruraledu.repository.AnswerRepository;
import com.ruraledu.repository.LessonRepository;
import com.ruraledu.repository.QuestionRepository;
import com.ruraledu.repository.QuizAttemptRepository;
import com.ruraledu.repository.StudentRepository;
import com.ruraledu.service.GamificationService.RewardOutcome;
import java.lang.reflect.Field;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;

@ExtendWith(MockitoExtension.class)
class QuizServiceTest {

    @Mock
    private LessonRepository lessonRepository;
    @Mock
    private QuestionRepository questionRepository;
    @Mock
    private StudentRepository studentRepository;
    @Mock
    private QuizAttemptRepository quizAttemptRepository;
    @Mock
    private AnswerRepository answerRepository;
    @Mock
    private GamificationService gamificationService;

    private QuizService quizService;

    @BeforeEach
    void setUp() {
        quizService = new QuizService(
                lessonRepository,
                questionRepository,
                studentRepository,
                quizAttemptRepository,
                answerRepository,
                gamificationService
        );
    }

    @Test
    void getQuizForLessonReturnsQuestionsWithoutCorrectAnswers() throws Exception {
        Lesson lesson = buildLesson(10L);
        List<Question> questions = List.of(
                buildQuestion(100L, lesson, "What is 1/2 + 1/2?", "1", "B"),
                buildQuestion(101L, lesson, "What is 3/4 as decimal?", "0.75", "C")
        );
        when(lessonRepository.findByIdWithSubject(10L)).thenReturn(Optional.of(lesson));
        when(questionRepository.findByLessonIdOrderByIdAsc(10L)).thenReturn(questions);

        QuizDto quiz = quizService.getQuizForLesson(10L);
        assertEquals(10L, quiz.lessonId());
        assertEquals("Mathematics", quiz.subjectName());
        assertEquals(2, quiz.questions().size());
        assertEquals("What is 1/2 + 1/2?", quiz.questions().get(0).questionText());
    }

    @Test
    @SuppressWarnings("unchecked")
    void submitQuizPersistsAttemptAnswersAndAwardsRewards() throws Exception {
        Student student = buildStudent(5L);
        Lesson lesson = buildLesson(10L);
        List<Question> questions = List.of(
                buildQuestion(100L, lesson, "Q1", "Explain 1", "B"),
                buildQuestion(101L, lesson, "Q2", "Explain 2", "C"),
                buildQuestion(102L, lesson, "Q3", "Explain 3", "A")
        );
        when(studentRepository.findById(5L)).thenReturn(Optional.of(student));
        when(lessonRepository.findByIdWithSubject(10L)).thenReturn(Optional.of(lesson));
        when(questionRepository.findByLessonIdOrderByIdAsc(10L)).thenReturn(questions);
        when(quizAttemptRepository.save(any(QuizAttempt.class))).thenAnswer(invocation -> {
            QuizAttempt attempt = invocation.getArgument(0);
            setField(attempt, "id", 55L);
            setField(attempt, "completedAt", Instant.parse("2026-12-17T12:00:00Z"));
            return attempt;
        });
        when(answerRepository.saveAll(anyList())).thenAnswer(invocation -> invocation.getArgument(0));
        when(gamificationService.awardQuizRewards(any(), any(), any())).thenReturn(new RewardOutcome(
                25, 25, 1, 1,
                List.of(new BadgeDto(1L, "FIRST_STEP", "First Step", "First quiz", "QUIZZES_COMPLETED", 1, "sparkles"))
        ));

        SubmitQuizRequest request = new SubmitQuizRequest(List.of(
                new AnswerSubmission(100L, "b"),
                new AnswerSubmission(101L, "A"),
                new AnswerSubmission(102L, "A")
        ));

        QuizResultDto result = quizService.submitQuiz(5L, 10L, request);
        assertEquals(55L, result.attemptId());
        assertEquals(2, result.score());
        assertEquals(3, result.totalQuestions());
        assertEquals(67, result.scorePercent());
        assertEquals(25, result.pointsEarned());
        assertEquals(1, result.currentStreak());
        assertEquals(1, result.newlyEarnedBadges().size());
        assertNotNull(result.completedAt());
        assertTrue(result.results().get(0).correct());
        assertEquals("B", result.results().get(0).selectedOption());
        assertFalse(result.results().get(1).correct());
        assertEquals("C", result.results().get(1).correctOption());
        assertTrue(result.results().get(2).correct());

        ArgumentCaptor<List<Answer>> answersCaptor = ArgumentCaptor.forClass(List.class);
        verify(answerRepository).saveAll(answersCaptor.capture());
        List<Answer> savedAnswers = answersCaptor.getValue();
        assertEquals(3, savedAnswers.size());
    }

    @Test
    void submitQuizRejectsIncompleteOrUnknownQuestions() throws Exception {
        Student student = buildStudent(5L);
        Lesson lesson = buildLesson(10L);
        List<Question> questions = List.of(
                buildQuestion(100L, lesson, "Q1", "E1", "A"),
                buildQuestion(101L, lesson, "Q2", "E2", "B")
        );
        when(studentRepository.findById(5L)).thenReturn(Optional.of(student));
        when(lessonRepository.findByIdWithSubject(10L)).thenReturn(Optional.of(lesson));
        when(questionRepository.findByLessonIdOrderByIdAsc(10L)).thenReturn(questions);

        ApiException incomplete = assertThrows(ApiException.class, () -> quizService.submitQuiz(
                5L, 10L, new SubmitQuizRequest(List.of(new AnswerSubmission(100L, "A")))));
        assertEquals(HttpStatus.BAD_REQUEST, incomplete.getStatus());

        ApiException unknown = assertThrows(ApiException.class, () -> quizService.submitQuiz(
                5L, 10L, new SubmitQuizRequest(List.of(
                        new AnswerSubmission(100L, "A"),
                        new AnswerSubmission(999L, "B")))));
        assertEquals(HttpStatus.BAD_REQUEST, unknown.getStatus());
    }

    private Student buildStudent(Long id) throws Exception {
        Student student = new Student();
        setField(student, "id", id);
        student.setFullName("Asha Devi");
        student.setEmail("asha@rural.edu");
        student.setGrade(7);
        return student;
    }

    private Lesson buildLesson(Long id) throws Exception {
        Subject subject = new Subject();
        setField(subject, "id", 1L);
        subject.setName("Mathematics");

        Lesson lesson = new Lesson();
        setField(lesson, "id", id);
        lesson.setSubject(subject);
        lesson.setGrade(7);
        lesson.setTitle("Operations on Fractions & Decimals");
        lesson.setTopic("Fractions & Decimals");
        return lesson;
    }

    private Question buildQuestion(Long id, Lesson lesson, String text, String explanation, String correct) throws Exception {
        Question q = new Question();
        setField(q, "id", id);
        q.setLesson(lesson);
        q.setTopic(lesson.getTopic());
        q.setQuestionText(text);
        q.setOptionA("Opt A");
        q.setOptionB("Opt B");
        q.setOptionC("Opt C");
        q.setOptionD("Opt D");
        q.setCorrectOption(correct);
        q.setExplanation(explanation);
        q.setDifficulty("EASY");
        return q;
    }

    private static void setField(Object target, String fieldName, Object value) throws Exception {
        Field field = target.getClass().getDeclaredField(fieldName);
        field.setAccessible(true);
        field.set(target, value);
    }
}
