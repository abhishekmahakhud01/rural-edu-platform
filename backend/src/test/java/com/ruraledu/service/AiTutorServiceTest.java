package com.ruraledu.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.ruraledu.dto.TopicAnalysisDto;
import com.ruraledu.dto.TopicAnalysisDto.MistakeSummaryDto;
import com.ruraledu.dto.TopicAnalysisDto.TopicPerformanceDto;
import com.ruraledu.dto.TutorRequest;
import com.ruraledu.dto.TutorResponse;
import com.ruraledu.entity.Lesson;
import com.ruraledu.entity.Student;
import com.ruraledu.entity.Subject;
import com.ruraledu.repository.LessonRepository;
import com.ruraledu.repository.StudentRepository;
import java.lang.reflect.Field;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class AiTutorServiceTest {

    @Mock
    private StudentRepository studentRepository;
    @Mock
    private LessonRepository lessonRepository;
    @Mock
    private TopicAnalysisService topicAnalysisService;
    @Mock
    private GeminiClient geminiClient;

    private AiTutorService aiTutorService;

    @BeforeEach
    void setUp() {
        aiTutorService = new AiTutorService(
                studentRepository,
                lessonRepository,
                topicAnalysisService,
                geminiClient,
                new ObjectMapper()
        );
    }

    @Test
    void askTutorSendsWeakTopicsAndMistakesToGeminiAndReturnsRecommendations() throws Exception {
        Student student = new Student();
        setId(student, 3L);
        student.setFullName("Asha Devi");
        student.setGrade(7);
        student.setPreferredLanguage("hi");

        Subject math = new Subject();
        setId(math, 1L);
        math.setName("Mathematics");

        Lesson fractions = new Lesson();
        setId(fractions, 10L);
        fractions.setSubject(math);
        fractions.setGrade(7);
        fractions.setTitle("Operations on Fractions & Decimals");
        fractions.setTopic("Fractions & Decimals");
        fractions.setSummary("Convert fractions and decimals.");
        fractions.setContent("Lesson body");

        TopicPerformanceDto weakTopic = new TopicPerformanceDto(
                "Fractions & Decimals", "Mathematics", 10L, "Operations on Fractions & Decimals",
                3, 1, 2, 33, "WEAK");
        MistakeSummaryDto mistake = new MistakeSummaryDto(
                14L, "Mathematics", "Fractions & Decimals", 10L, "Operations on Fractions & Decimals",
                "What is 1/3 + 1/6?", "A", "B", "1/3 = 2/6 so 2/6 + 1/6 = 1/2.");

        when(studentRepository.findById(3L)).thenReturn(Optional.of(student));
        when(topicAnalysisService.analyzeStudentTopics(3L)).thenReturn(new TopicAnalysisDto(
                3, 33, 1, 0, 0,
                List.of(weakTopic), List.of(weakTopic), List.of(), List.of(mistake)
        ));
        when(lessonRepository.findByGradeWithSubject(7)).thenReturn(List.of(fractions));
        when(geminiClient.isConfigured()).thenReturn(true);
        when(geminiClient.generateJsonContent(anyString())).thenReturn("""
                {
                  "explanation": "To add fractions with different denominators, first make the bottom numbers match.",
                  "keySteps": ["Rewrite 1/3 as 2/6", "Add numerators: 2 + 1 = 3", "Simplify 3/6 to 1/2"],
                  "commonMistakes": ["Adding denominators directly (3 + 6 = 9) is incorrect."]
                }
                """);

        TutorResponse response = aiTutorService.askTutor(3L, new TutorRequest(null, "Why did I miss 1/3 + 1/6?"));

        assertEquals("Fractions & Decimals", response.focusTopic());
        assertEquals("Mathematics", response.subjectName());
        assertEquals("hi", response.language());
        assertEquals("GEMINI", response.poweredBy());
        assertTrue(response.explanation().contains("different denominators"));
        assertEquals(3, response.keySteps().size());
        assertEquals(1, response.commonMistakes().size());
        assertEquals(1, response.recommendedLessons().size());
        assertEquals(10L, response.recommendedLessons().get(0).lessonId());

        ArgumentCaptor<String> promptCaptor = ArgumentCaptor.forClass(String.class);
        verify(geminiClient).generateJsonContent(promptCaptor.capture());
        String sentPrompt = promptCaptor.getValue();
        assertTrue(sentPrompt.contains("What is 1/3 + 1/6?"));
        assertTrue(sentPrompt.contains("Student chose: A"));
        assertTrue(sentPrompt.contains("Fractions & Decimals"));
        assertTrue(sentPrompt.contains("Hindi"));
    }

    @Test
    void askTutorReturnsOfflineStudyGuideWhenGeminiKeyNotConfigured() throws Exception {
        Student student = new Student();
        setId(student, 4L);
        student.setFullName("Ravi Kumar");
        student.setGrade(7);

        Subject math = new Subject();
        setId(math, 1L);
        math.setName("Mathematics");

        Lesson fractions = new Lesson();
        setId(fractions, 10L);
        fractions.setSubject(math);
        fractions.setGrade(7);
        fractions.setTitle("Operations on Fractions & Decimals");
        fractions.setTopic("Fractions & Decimals");
        fractions.setSummary("Summary");
        fractions.setContent("Every fraction can be written as a decimal.");

        TopicPerformanceDto weakTopic = new TopicPerformanceDto(
                "Fractions & Decimals", "Mathematics", 10L, "Operations on Fractions & Decimals",
                3, 0, 3, 0, "WEAK");

        when(studentRepository.findById(4L)).thenReturn(Optional.of(student));
        when(topicAnalysisService.analyzeStudentTopics(4L)).thenReturn(new TopicAnalysisDto(
                3, 0, 1, 0, 0,
                List.of(weakTopic), List.of(weakTopic), List.of(), List.of()
        ));
        when(lessonRepository.findByGradeWithSubject(7)).thenReturn(List.of(fractions));
        when(geminiClient.isConfigured()).thenReturn(false);

        TutorResponse response = aiTutorService.askTutor(4L, new TutorRequest("Fractions & Decimals", ""));

        assertEquals("OFFLINE_STUDY_GUIDE", response.poweredBy());
        assertTrue(response.explanation().contains("Every fraction can be written as a decimal."));
        assertEquals(1, response.recommendedLessons().size());
    }

    private static void setId(Object target, Long id) throws Exception {
        Field field = target.getClass().getDeclaredField("id");
        field.setAccessible(true);
        field.set(target, id);
    }
}
