package com.ruraledu.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.ruraledu.dto.TopicAnalysisDto;
import com.ruraledu.dto.TopicAnalysisDto.MistakeSummaryDto;
import com.ruraledu.dto.TopicAnalysisDto.TopicPerformanceDto;
import com.ruraledu.dto.TutorRequest;
import com.ruraledu.dto.TutorResponse;
import com.ruraledu.dto.TutorResponse.RecommendedLessonDto;
import com.ruraledu.entity.Lesson;
import com.ruraledu.entity.Student;
import com.ruraledu.exception.ApiException;
import com.ruraledu.repository.LessonRepository;
import com.ruraledu.repository.StudentRepository;
import com.ruraledu.util.SupportedLanguages;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Generates personalized explanations and lesson recommendations using Gemini AI
 * grounded in each student's weak topics and saved incorrect quiz answers.
 */
@Service
public class AiTutorService {

    private final StudentRepository studentRepository;
    private final LessonRepository lessonRepository;
    private final TopicAnalysisService topicAnalysisService;
    private final GeminiClient geminiClient;
    private final ObjectMapper objectMapper;

    public AiTutorService(
            StudentRepository studentRepository,
            LessonRepository lessonRepository,
            TopicAnalysisService topicAnalysisService,
            GeminiClient geminiClient,
            ObjectMapper objectMapper) {
        this.studentRepository = studentRepository;
        this.lessonRepository = lessonRepository;
        this.topicAnalysisService = topicAnalysisService;
        this.geminiClient = geminiClient;
        this.objectMapper = objectMapper;
    }

    @Transactional(readOnly = true)
    public TutorResponse askTutor(Long studentId, TutorRequest request) {
        Student student = studentRepository.findById(studentId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Student account not found."));

        TopicAnalysisDto analysis = topicAnalysisService.analyzeStudentTopics(studentId);
        List<Lesson> gradeLessons = lessonRepository.findByGradeWithSubject(student.getGrade());

        String requestedTopic = request != null && request.topic() != null ? request.topic().trim() : "";
        String customQuestion = request != null && request.question() != null ? request.question().trim() : "";
        String language = request != null && request.language() != null && !request.language().isBlank()
                ? SupportedLanguages.normalize(request.language())
                : SupportedLanguages.normalize(student.getPreferredLanguage());

        TopicSelection selection = resolveFocusTopic(requestedTopic, analysis, gradeLessons);
        List<MistakeSummaryDto> relevantMistakes = filterRelevantMistakes(selection.topic(), analysis.recentMistakes());
        List<RecommendedLessonDto> recommendations = buildRecommendations(
                selection.topic(), student.getGrade(), analysis, gradeLessons);

        if (!geminiClient.isConfigured()) {
            return buildOfflineFallback(student, selection, language, customQuestion, relevantMistakes, recommendations);
        }

        String prompt = buildPrompt(student, selection, language, customQuestion, analysis, relevantMistakes, gradeLessons);
        String jsonText = geminiClient.generateJsonContent(prompt);
        return parseGeminiPayload(jsonText, selection, language, recommendations);
    }

    private TopicSelection resolveFocusTopic(
            String requestedTopic,
            TopicAnalysisDto analysis,
            List<Lesson> gradeLessons) {
        if (!requestedTopic.isBlank()) {
            for (TopicPerformanceDto t : analysis.topics()) {
                if (t.topic().equalsIgnoreCase(requestedTopic)) {
                    return new TopicSelection(t.topic(), t.subjectName());
                }
            }
            for (Lesson l : gradeLessons) {
                if (l.getTopic().equalsIgnoreCase(requestedTopic)) {
                    return new TopicSelection(l.getTopic(), l.getSubject().getName());
                }
            }
            return new TopicSelection(requestedTopic, "General");
        }

        if (!analysis.weakTopics().isEmpty()) {
            TopicPerformanceDto weakest = analysis.weakTopics().get(0);
            return new TopicSelection(weakest.topic(), weakest.subjectName());
        }
        if (!analysis.topics().isEmpty()) {
            TopicPerformanceDto first = analysis.topics().get(0);
            return new TopicSelection(first.topic(), first.subjectName());
        }
        if (!gradeLessons.isEmpty()) {
            Lesson firstLesson = gradeLessons.get(0);
            return new TopicSelection(firstLesson.getTopic(), firstLesson.getSubject().getName());
        }
        return new TopicSelection("Core Concepts", "General");
    }

    private List<MistakeSummaryDto> filterRelevantMistakes(String focusTopic, List<MistakeSummaryDto> recentMistakes) {
        List<MistakeSummaryDto> matching = recentMistakes.stream()
                .filter(m -> m.topic().equalsIgnoreCase(focusTopic))
                .limit(5)
                .toList();
        if (!matching.isEmpty()) {
            return matching;
        }
        return recentMistakes.stream().limit(3).toList();
    }

    private List<RecommendedLessonDto> buildRecommendations(
            String focusTopic,
            int grade,
            TopicAnalysisDto analysis,
            List<Lesson> gradeLessons) {
        Map<Long, RecommendedLessonDto> ordered = new LinkedHashMap<>();

        Map<String, TopicPerformanceDto> weakMap = analysis.weakTopics().stream()
                .collect(Collectors.toMap(t -> t.topic().toLowerCase(), t -> t, (a, b) -> a));

        for (Lesson lesson : gradeLessons) {
            if (lesson.getTopic().equalsIgnoreCase(focusTopic)) {
                TopicPerformanceDto weakInfo = weakMap.get(lesson.getTopic().toLowerCase());
                String reason = weakInfo != null
                        ? "Focus topic (" + weakInfo.accuracyPercent() + "% accuracy) — revise this lesson first"
                        : "Matches your selected topic in Class " + grade;
                ordered.putIfAbsent(lesson.getId(), toRecommendation(lesson, reason));
            }
        }

        for (TopicPerformanceDto weak : analysis.weakTopics()) {
            if (ordered.size() >= 3) {
                break;
            }
            if (!ordered.containsKey(weak.lessonId())) {
                ordered.put(weak.lessonId(), new RecommendedLessonDto(
                        weak.lessonId(),
                        weak.lessonTitle(),
                        weak.subjectName(),
                        weak.topic(),
                        grade,
                        "Weak topic (" + weak.accuracyPercent() + "% accuracy) — needs revision"
                ));
            }
        }

        Set<Long> completedIds = analysis.topics().stream()
                .map(TopicPerformanceDto::lessonId)
                .collect(Collectors.toSet());
        for (Lesson lesson : gradeLessons) {
            if (ordered.size() >= 3) {
                break;
            }
            if (!completedIds.contains(lesson.getId()) && !ordered.containsKey(lesson.getId())) {
                ordered.put(lesson.getId(), toRecommendation(lesson, "Next recommended Class " + grade + " lesson"));
            }
        }

        for (Lesson lesson : gradeLessons) {
            if (ordered.size() >= 3) {
                break;
            }
            ordered.putIfAbsent(lesson.getId(), toRecommendation(lesson, "Class " + grade + " practice"));
        }

        return new ArrayList<>(ordered.values());
    }

    private RecommendedLessonDto toRecommendation(Lesson lesson, String reason) {
        return new RecommendedLessonDto(
                lesson.getId(),
                lesson.getTitle(),
                lesson.getSubject().getName(),
                lesson.getTopic(),
                lesson.getGrade(),
                reason
        );
    }

    private String buildPrompt(
            Student student,
            TopicSelection selection,
            String language,
            String customQuestion,
            TopicAnalysisDto analysis,
            List<MistakeSummaryDto> relevantMistakes,
            List<Lesson> gradeLessons) {
        StringBuilder sb = new StringBuilder();
        sb.append("You are a warm, encouraging rural-school tutor teaching Class ")
                .append(student.getGrade())
                .append(" student ").append(student.getFullName()).append(".\n");
        sb.append("Respond in ").append(SupportedLanguages.promptInstruction(language))
                .append(" using simple, everyday examples and short sentences.\n\n");
        sb.append("Focus Subject: ").append(selection.subjectName()).append("\n");
        sb.append("Focus Topic: ").append(selection.topic()).append("\n");

        if (!customQuestion.isBlank()) {
            sb.append("Student Question: ").append(customQuestion).append("\n");
        }

        if (!analysis.weakTopics().isEmpty()) {
            sb.append("\nStudent's Weak Topics (<60% accuracy):\n");
            for (TopicPerformanceDto weak : analysis.weakTopics()) {
                sb.append("- ").append(weak.subjectName()).append(" / ").append(weak.topic())
                        .append(": ").append(weak.accuracyPercent()).append("% (")
                        .append(weak.correctCount()).append("/").append(weak.totalAnswered()).append(")\n");
            }
        }

        if (!relevantMistakes.isEmpty()) {
            sb.append("\nRecent Incorrect Quiz Answers:\n");
            for (MistakeSummaryDto m : relevantMistakes) {
                sb.append("- Topic: ").append(m.topic())
                        .append(" | Question: ").append(m.questionText())
                        .append(" | Student chose: ").append(m.selectedOption())
                        .append(" | Correct option: ").append(m.correctOption());
                if (m.explanation() != null && !m.explanation().isBlank()) {
                    sb.append(" | Note: ").append(m.explanation());
                }
                sb.append("\n");
            }
        }

        Lesson matchingLesson = gradeLessons.stream()
                .filter(l -> l.getTopic().equalsIgnoreCase(selection.topic()))
                .findFirst()
                .orElse(null);
        if (matchingLesson != null) {
            sb.append("\nClass ").append(student.getGrade()).append(" Lesson Context (")
                    .append(matchingLesson.getTitle()).append("): ")
                    .append(matchingLesson.getSummary()).append("\n");
        }

        sb.append("\nRespond ONLY as valid JSON with exactly these fields:\n");
        sb.append("{\n");
        sb.append("  \"explanation\": \"3-5 simple sentences explaining the concept and directly addressing why their wrong answers happened\",\n");
        sb.append("  \"keySteps\": [\"step 1 or worked example\", \"step 2\", \"step 3\"],\n");
        sb.append("  \"commonMistakes\": [\"mistake to avoid 1\", \"mistake to avoid 2\"]\n");
        sb.append("}\n");
        return sb.toString();
    }

    private TutorResponse parseGeminiPayload(
            String jsonText,
            TopicSelection selection,
            String language,
            List<RecommendedLessonDto> recommendations) {
        try {
            JsonNode root = objectMapper.readTree(jsonText);
            String explanation = root.path("explanation").asText("").trim();
            if (explanation.isBlank()) {
                explanation = jsonText;
            }
            List<String> keySteps = readStringArray(root.path("keySteps"));
            List<String> commonMistakes = readStringArray(root.path("commonMistakes"));

            return new TutorResponse(
                    selection.topic(),
                    selection.subjectName(),
                    language,
                    "GEMINI",
                    explanation,
                    keySteps,
                    commonMistakes,
                    recommendations
            );
        } catch (Exception ex) {
            return new TutorResponse(
                    selection.topic(),
                    selection.subjectName(),
                    language,
                    "GEMINI",
                    jsonText,
                    List.of(),
                    List.of(),
                    recommendations
            );
        }
    }

    private List<String> readStringArray(JsonNode node) {
        List<String> list = new ArrayList<>();
        if (node != null && node.isArray()) {
            for (JsonNode item : node) {
                String value = item.asText("").trim();
                if (!value.isEmpty()) {
                    list.add(value);
                }
            }
        }
        return list;
    }

    private TutorResponse buildOfflineFallback(
            Student student,
            TopicSelection selection,
            String language,
            String customQuestion,
            List<MistakeSummaryDto> relevantMistakes,
            List<RecommendedLessonDto> recommendations) {
        StringBuilder explanation = new StringBuilder();
        explanation.append("Live Gemini AI is currently in offline study-guide mode (GEMINI_API_KEY is not set). ");
        explanation.append("Here is a personalized Class ").append(student.getGrade())
                .append(" review for ").append(selection.topic()).append(": ");
        if (!customQuestion.isBlank()) {
            explanation.append("Regarding \"").append(customQuestion).append("\", ");
        }
        Lesson matchingLesson = lessonRepository.findByGradeWithSubject(student.getGrade()).stream()
                .filter(l -> l.getTopic().equalsIgnoreCase(selection.topic()))
                .findFirst()
                .orElse(null);
        if (matchingLesson != null) {
            explanation.append(matchingLesson.getContent());
        } else {
            explanation.append("Review the lesson examples carefully and practice solving step by step before retaking the quiz.");
        }

        List<String> keySteps = new ArrayList<>();
        keySteps.add("Read the core rule in the recommended lesson below before starting the quiz.");
        keySteps.add("Work through each question step by step on paper before selecting A, B, C, or D.");
        keySteps.add("Retake the lesson quiz to bring this topic above 80% accuracy.");

        List<String> commonMistakes = new ArrayList<>();
        for (MistakeSummaryDto m : relevantMistakes) {
            String note = m.explanation() != null && !m.explanation().isBlank()
                    ? m.explanation()
                    : "Correct option was " + m.correctOption();
            commonMistakes.add("\"" + m.questionText() + "\" — You selected " + m.selectedOption()
                    + ", correct answer is " + m.correctOption() + ". " + note);
        }
        if (commonMistakes.isEmpty()) {
            commonMistakes.add("No missed questions recorded for this topic yet—try a quiz to test your understanding.");
        }

        return new TutorResponse(
                selection.topic(),
                selection.subjectName(),
                language,
                "OFFLINE_STUDY_GUIDE",
                explanation.toString(),
                keySteps,
                commonMistakes,
                recommendations
        );
    }

    private record TopicSelection(String topic, String subjectName) {
    }
}
