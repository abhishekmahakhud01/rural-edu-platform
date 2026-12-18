package com.ruraledu.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.ruraledu.dto.AiPracticeQuizDto;
import com.ruraledu.dto.AiPracticeRequest;
import com.ruraledu.dto.AiPracticeResultDto;
import com.ruraledu.dto.SubmitQuizRequest;
import com.ruraledu.dto.SubmitQuizRequest.AnswerSubmission;
import com.ruraledu.dto.TopicAnalysisDto;
import com.ruraledu.dto.TopicAnalysisDto.TopicPerformanceDto;
import com.ruraledu.entity.AiPracticeQuestion;
import com.ruraledu.entity.AiPracticeSession;
import com.ruraledu.entity.Lesson;
import com.ruraledu.entity.PointsTransaction;
import com.ruraledu.entity.Student;
import com.ruraledu.entity.Subject;
import com.ruraledu.exception.ApiException;
import com.ruraledu.repository.AiPracticeQuestionRepository;
import com.ruraledu.repository.AiPracticeSessionRepository;
import com.ruraledu.repository.LessonRepository;
import com.ruraledu.repository.PointsTransactionRepository;
import com.ruraledu.repository.QuestionRepository;
import com.ruraledu.repository.StudentRepository;
import java.lang.reflect.Field;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicLong;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;

@ExtendWith(MockitoExtension.class)
class AiPracticeServiceTest {

    @Mock
    private StudentRepository studentRepository;
    @Mock
    private LessonRepository lessonRepository;
    @Mock
    private QuestionRepository questionRepository;
    @Mock
    private TopicAnalysisService topicAnalysisService;
    @Mock
    private GeminiClient geminiClient;
    @Mock
    private AiPracticeSessionRepository sessionRepository;
    @Mock
    private AiPracticeQuestionRepository practiceQuestionRepository;
    @Mock
    private PointsTransactionRepository pointsTransactionRepository;

    private AiPracticeService aiPracticeService;

    @BeforeEach
    void setUp() {
        aiPracticeService = new AiPracticeService(
                studentRepository,
                lessonRepository,
                questionRepository,
                topicAnalysisService,
                geminiClient,
                sessionRepository,
                practiceQuestionRepository,
                pointsTransactionRepository,
                new ObjectMapper()
        );
    }

    @Test
    @SuppressWarnings("unchecked")
    void generatePracticeUsesGeminiAndSavesSessionQuestions() throws Exception {
        Student student = buildStudent(5L, 7, 40);
        Lesson fractions = buildLesson(10L, "Mathematics", "Fractions & Decimals");
        TopicPerformanceDto weak = new TopicPerformanceDto(
                "Fractions & Decimals", "Mathematics", 10L, "Operations on Fractions & Decimals",
                3, 1, 2, 33, "WEAK");

        when(studentRepository.findById(5L)).thenReturn(Optional.of(student));
        when(topicAnalysisService.analyzeStudentTopics(5L)).thenReturn(new TopicAnalysisDto(
                3, 33, 1, 0, 0, List.of(weak), List.of(weak), List.of(), List.of()
        ));
        when(lessonRepository.findByGradeWithSubject(7)).thenReturn(List.of(fractions));
        when(geminiClient.isConfigured()).thenReturn(true);
        when(geminiClient.generateJsonContent(anyString())).thenReturn("""
                {
                  "questions": [
                    {
                      "questionText": "What is 1/2 + 1/4?",
                      "optionA": "1/6",
                      "optionB": "3/4",
                      "optionC": "2/6",
                      "optionD": "1",
                      "correctOption": "B",
                      "explanation": "1/2 = 2/4, and 2/4 + 1/4 = 3/4."
                    },
                    {
                      "questionText": "Write 1/5 as a decimal.",
                      "optionA": "0.2",
                      "optionB": "0.5",
                      "optionC": "0.15",
                      "optionD": "1.5",
                      "correctOption": "A",
                      "explanation": "1 divided by 5 equals 0.2."
                    }
                  ]
                }
                """);

        when(sessionRepository.save(any(AiPracticeSession.class))).thenAnswer(inv -> {
            AiPracticeSession s = inv.getArgument(0);
            setField(s, "id", 88L);
            return s;
        });

        AtomicLong idGen = new AtomicLong(1000L);
        when(practiceQuestionRepository.saveAll(anyList())).thenAnswer(inv -> {
            List<AiPracticeQuestion> list = inv.getArgument(0);
            for (AiPracticeQuestion q : list) {
                setField(q, "id", idGen.getAndIncrement());
            }
            return list;
        });

        AiPracticeQuizDto quiz = aiPracticeService.generatePractice(
                5L, new AiPracticeRequest(null, 2, "HARD", "Word problems on village market prices"));

        assertEquals(88L, quiz.sessionId());
        assertEquals("GEMINI", quiz.poweredBy());
        assertEquals("Fractions & Decimals", quiz.topic());
        assertEquals(2, quiz.questions().size());
        assertEquals("HARD", quiz.questions().get(0).difficulty());
        assertEquals("What is 1/2 + 1/4?", quiz.questions().get(0).questionText());

        ArgumentCaptor<String> promptCaptor = ArgumentCaptor.forClass(String.class);
        verify(geminiClient).generateJsonContent(promptCaptor.capture());
        assertTrue(promptCaptor.getValue().contains("Difficulty level: HARD"));
        assertTrue(promptCaptor.getValue().contains("Word problems on village market prices"));
    }

    @Test
    void submitPracticeScoresAnswersAwardsPointsAndPreventsDoubleSubmit() throws Exception {
        Student student = buildStudent(5L, 7, 40);
        AiPracticeSession session = new AiPracticeSession();
        setField(session, "id", 88L);
        session.setStudent(student);
        session.setSubjectName("Mathematics");
        session.setTopic("Fractions & Decimals");
        session.setGrade(7);
        session.setPoweredBy("GEMINI");
        session.setTotalQuestions(2);
        session.setCompleted(false);

        AiPracticeQuestion q1 = buildPracticeQuestion(1000L, session, "Q1", "B", "Exp 1");
        AiPracticeQuestion q2 = buildPracticeQuestion(1001L, session, "Q2", "A", "Exp 2");

        when(sessionRepository.findByIdAndStudentId(88L, 5L)).thenReturn(Optional.of(session));
        when(practiceQuestionRepository.findBySessionIdOrderByIdAsc(88L)).thenReturn(List.of(q1, q2));
        when(studentRepository.findById(5L)).thenReturn(Optional.of(student));
        when(sessionRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(studentRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(pointsTransactionRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        AiPracticeResultDto result = aiPracticeService.submitPractice(5L, 88L, new SubmitQuizRequest(List.of(
                new AnswerSubmission(1000L, "B"),
                new AnswerSubmission(1001L, "C")
        )));

        assertEquals(1, result.score());
        assertEquals(2, result.totalQuestions());
        assertEquals(50, result.scorePercent());
        assertEquals(5, result.pointsEarned());
        assertEquals(45, result.totalPoints());
        assertTrue(result.results().get(0).correct());
        assertFalse(result.results().get(1).correct());
        verify(pointsTransactionRepository).save(any(PointsTransaction.class));

        // Second submission must be rejected with 409 CONFLICT
        ApiException conflict = assertThrows(ApiException.class, () -> aiPracticeService.submitPractice(
                5L, 88L, new SubmitQuizRequest(List.of(
                        new AnswerSubmission(1000L, "B"),
                        new AnswerSubmission(1001L, "A")))));
        assertEquals(HttpStatus.CONFLICT, conflict.getStatus());
    }

    private Student buildStudent(Long id, int grade, int points) throws Exception {
        Student s = new Student();
        setField(s, "id", id);
        s.setFullName("Asha Devi");
        s.setGrade(grade);
        s.setTotalPoints(points);
        return s;
    }

    private Lesson buildLesson(Long id, String subjectName, String topic) throws Exception {
        Subject subject = new Subject();
        setField(subject, "id", 1L);
        subject.setName(subjectName);
        Lesson l = new Lesson();
        setField(l, "id", id);
        l.setSubject(subject);
        l.setGrade(7);
        l.setTitle("Operations on Fractions & Decimals");
        l.setTopic(topic);
        return l;
    }

    private AiPracticeQuestion buildPracticeQuestion(
            Long id, AiPracticeSession session, String text, String correct, String exp) throws Exception {
        AiPracticeQuestion q = new AiPracticeQuestion();
        setField(q, "id", id);
        q.setSession(session);
        q.setQuestionText(text);
        q.setOptionA("A");
        q.setOptionB("B");
        q.setOptionC("C");
        q.setOptionD("D");
        q.setCorrectOption(correct);
        q.setExplanation(exp);
        return q;
    }

    private static void setField(Object target, String fieldName, Object value) throws Exception {
        Field field = target.getClass().getDeclaredField(fieldName);
        field.setAccessible(true);
        field.set(target, value);
    }
}
