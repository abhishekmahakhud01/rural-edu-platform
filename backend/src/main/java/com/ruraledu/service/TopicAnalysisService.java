package com.ruraledu.service;

import com.ruraledu.dto.TopicAnalysisDto;
import com.ruraledu.dto.TopicAnalysisDto.MistakeSummaryDto;
import com.ruraledu.dto.TopicAnalysisDto.TopicPerformanceDto;
import com.ruraledu.entity.Answer;
import com.ruraledu.entity.Lesson;
import com.ruraledu.entity.Question;
import com.ruraledu.repository.AnswerRepository;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Analyzes saved quiz answers per topic to classify weak, moderate, and strong areas.
 */
@Service
public class TopicAnalysisService {

    public static final int WEAK_THRESHOLD_PERCENT = 60;
    public static final int STRONG_THRESHOLD_PERCENT = 80;
    private static final int MAX_RECENT_MISTAKES = 10;

    private final AnswerRepository answerRepository;

    public TopicAnalysisService(AnswerRepository answerRepository) {
        this.answerRepository = answerRepository;
    }

    @Transactional(readOnly = true)
    public TopicAnalysisDto analyzeStudentTopics(Long studentId) {
        List<Answer> answers = answerRepository
                .findByStudentIdWithQuestionLessonAndSubjectOrderByAnsweredAtDesc(studentId);

        if (answers.isEmpty()) {
            return new TopicAnalysisDto(0, 0, 0, 0, 0, List.of(), List.of(), List.of(), List.of());
        }

        Map<String, TopicAccumulator> byTopic = new LinkedHashMap<>();
        List<MistakeSummaryDto> recentMistakes = new ArrayList<>();
        int totalCorrect = 0;

        for (Answer answer : answers) {
            Question question = answer.getQuestion();
            Lesson lesson = question.getLesson();
            String subjectName = lesson.getSubject().getName();
            String topic = question.getTopic();
            String key = subjectName + "::" + topic;

            TopicAccumulator acc = byTopic.computeIfAbsent(
                    key, k -> new TopicAccumulator(topic, subjectName, lesson.getId(), lesson.getTitle()));
            acc.total++;
            if (Boolean.TRUE.equals(answer.getIsCorrect())) {
                acc.correct++;
                totalCorrect++;
            } else if (recentMistakes.size() < MAX_RECENT_MISTAKES) {
                recentMistakes.add(new MistakeSummaryDto(
                        question.getId(),
                        subjectName,
                        topic,
                        lesson.getId(),
                        lesson.getTitle(),
                        question.getQuestionText(),
                        answer.getSelectedOption(),
                        question.getCorrectOption(),
                        question.getExplanation()
                ));
            }
        }

        List<TopicPerformanceDto> allTopics = byTopic.values().stream()
                .map(TopicAccumulator::toDto)
                .sorted(Comparator.comparingInt(TopicPerformanceDto::accuracyPercent)
                        .thenComparing(Comparator.comparingInt(TopicPerformanceDto::incorrectCount).reversed())
                        .thenComparing(TopicPerformanceDto::topic))
                .toList();

        List<TopicPerformanceDto> weakTopics = allTopics.stream()
                .filter(t -> "WEAK".equals(t.status()))
                .toList();
        List<TopicPerformanceDto> strongTopics = allTopics.stream()
                .filter(t -> "STRONG".equals(t.status()))
                .sorted(Comparator.comparingInt(TopicPerformanceDto::accuracyPercent).reversed()
                        .thenComparing(TopicPerformanceDto::topic))
                .toList();
        int needsPracticeCount = (int) allTopics.stream()
                .filter(t -> "NEEDS_PRACTICE".equals(t.status()))
                .count();

        int overallAccuracy = (int) Math.round((totalCorrect * 100.0) / answers.size());

        return new TopicAnalysisDto(
                answers.size(),
                overallAccuracy,
                weakTopics.size(),
                needsPracticeCount,
                strongTopics.size(),
                allTopics,
                weakTopics,
                strongTopics,
                recentMistakes
        );
    }

    static String classifyStatus(int accuracyPercent) {
        if (accuracyPercent < WEAK_THRESHOLD_PERCENT) {
            return "WEAK";
        }
        if (accuracyPercent < STRONG_THRESHOLD_PERCENT) {
            return "NEEDS_PRACTICE";
        }
        return "STRONG";
    }

    private static final class TopicAccumulator {
        private final String topic;
        private final String subjectName;
        private final Long lessonId;
        private final String lessonTitle;
        private int total;
        private int correct;

        private TopicAccumulator(String topic, String subjectName, Long lessonId, String lessonTitle) {
            this.topic = topic;
            this.subjectName = subjectName;
            this.lessonId = lessonId;
            this.lessonTitle = lessonTitle;
        }

        private TopicPerformanceDto toDto() {
            int incorrect = total - correct;
            int accuracy = total == 0 ? 0 : (int) Math.round((correct * 100.0) / total);
            return new TopicPerformanceDto(
                    topic,
                    subjectName,
                    lessonId,
                    lessonTitle,
                    total,
                    correct,
                    incorrect,
                    accuracy,
                    classifyStatus(accuracy)
            );
        }
    }
}
