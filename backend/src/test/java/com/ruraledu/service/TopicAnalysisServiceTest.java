package com.ruraledu.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

import com.ruraledu.dto.TopicAnalysisDto;
import com.ruraledu.entity.Answer;
import com.ruraledu.entity.Lesson;
import com.ruraledu.entity.Question;
import com.ruraledu.entity.Subject;
import com.ruraledu.repository.AnswerRepository;
import java.lang.reflect.Field;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class TopicAnalysisServiceTest {

    @Mock
    private AnswerRepository answerRepository;

    private TopicAnalysisService topicAnalysisService;

    @BeforeEach
    void setUp() {
        topicAnalysisService = new TopicAnalysisService(answerRepository);
    }

    @Test
    void analyzeStudentTopicsSeparatesWeakModerateAndStrongTopics() throws Exception {
        Subject math = buildSubject(1L, "Mathematics");
        Subject science = buildSubject(2L, "Science");
        Subject english = buildSubject(3L, "English");

        Lesson fractions = buildLesson(10L, math, "Understanding Fractions", "Fractions");
        Lesson force = buildLesson(11L, science, "Force and Pressure", "Force & Motion");
        Lesson tenses = buildLesson(12L, english, "Simple Present & Past Tense", "Tenses");

        // Fractions: 1/3 correct -> 33% -> WEAK
        // Force & Motion: 2/3 correct -> 67% -> NEEDS_PRACTICE
        // Tenses: 3/3 correct -> 100% -> STRONG
        List<Answer> answers = List.of(
                buildAnswer(1L, fractions, "Q1?", "A", "B", false),
                buildAnswer(2L, fractions, "Q2?", "C", "A", false),
                buildAnswer(3L, fractions, "Q3?", "B", "B", true),
                buildAnswer(4L, force, "F1?", "A", "A", true),
                buildAnswer(5L, force, "F2?", "B", "C", false),
                buildAnswer(6L, force, "F3?", "D", "D", true),
                buildAnswer(7L, tenses, "T1?", "B", "B", true),
                buildAnswer(8L, tenses, "T2?", "A", "A", true),
                buildAnswer(9L, tenses, "T3?", "C", "C", true)
        );

        when(answerRepository.findByStudentIdWithQuestionLessonAndSubjectOrderByAnsweredAtDesc(5L))
                .thenReturn(answers);

        TopicAnalysisDto analysis = topicAnalysisService.analyzeStudentTopics(5L);

        assertEquals(9, analysis.totalAnswersAnalyzed());
        assertEquals(67, analysis.overallAccuracyPercent()); // 6/9
        assertEquals(1, analysis.weakTopicsCount());
        assertEquals(1, analysis.needsPracticeCount());
        assertEquals(1, analysis.strongTopicsCount());

        // Weakest topic first
        assertEquals("Fractions", analysis.topics().get(0).topic());
        assertEquals(33, analysis.topics().get(0).accuracyPercent());
        assertEquals("WEAK", analysis.topics().get(0).status());

        assertEquals(1, analysis.weakTopics().size());
        assertEquals("Fractions", analysis.weakTopics().get(0).topic());
        assertEquals(1, analysis.strongTopics().size());
        assertEquals("Tenses", analysis.strongTopics().get(0).topic());
        assertEquals(100, analysis.strongTopics().get(0).accuracyPercent());

        // 3 incorrect answers captured in recentMistakes
        assertEquals(3, analysis.recentMistakes().size());
        assertEquals("Q1?", analysis.recentMistakes().get(0).questionText());
    }

    @Test
    void analyzeStudentTopicsReturnsEmptySummaryWhenNoAnswers() {
        when(answerRepository.findByStudentIdWithQuestionLessonAndSubjectOrderByAnsweredAtDesc(9L))
                .thenReturn(List.of());

        TopicAnalysisDto analysis = topicAnalysisService.analyzeStudentTopics(9L);

        assertEquals(0, analysis.totalAnswersAnalyzed());
        assertEquals(0, analysis.overallAccuracyPercent());
        assertTrue(analysis.topics().isEmpty());
        assertTrue(analysis.recentMistakes().isEmpty());
    }

    private Subject buildSubject(Long id, String name) throws Exception {
        Subject subject = new Subject();
        setId(subject, id);
        subject.setName(name);
        return subject;
    }

    private Lesson buildLesson(Long id, Subject subject, String title, String topic) throws Exception {
        Lesson lesson = new Lesson();
        setId(lesson, id);
        lesson.setSubject(subject);
        lesson.setGrade(7);
        lesson.setTitle(title);
        lesson.setTopic(topic);
        return lesson;
    }

    private Answer buildAnswer(
            Long qId,
            Lesson lesson,
            String questionText,
            String selected,
            String correct,
            boolean isCorrect) throws Exception {
        Question q = new Question();
        setId(q, qId);
        q.setLesson(lesson);
        q.setTopic(lesson.getTopic());
        q.setQuestionText(questionText);
        q.setCorrectOption(correct);
        q.setExplanation("Explanation");

        Answer a = new Answer();
        a.setQuestion(q);
        a.setSelectedOption(selected);
        a.setIsCorrect(isCorrect);
        return a;
    }

    private static void setId(Object target, Long id) throws Exception {
        Field field = target.getClass().getDeclaredField("id");
        field.setAccessible(true);
        field.set(target, id);
    }
}
