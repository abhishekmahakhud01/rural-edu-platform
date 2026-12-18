package com.ruraledu.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.ruraledu.dto.AiPracticeQuizDto;
import com.ruraledu.dto.AiPracticeRequest;
import com.ruraledu.dto.AiPracticeResultDto;
import com.ruraledu.dto.QuizQuestionDto;
import com.ruraledu.dto.QuizResultDto.QuestionFeedbackDto;
import com.ruraledu.dto.SubmitQuizRequest;
import com.ruraledu.dto.TopicAnalysisDto;
import com.ruraledu.dto.TopicAnalysisDto.MistakeSummaryDto;
import com.ruraledu.dto.TopicAnalysisDto.TopicPerformanceDto;
import com.ruraledu.entity.AiPracticeQuestion;
import com.ruraledu.entity.AiPracticeSession;
import com.ruraledu.entity.Lesson;
import com.ruraledu.entity.PointsTransaction;
import com.ruraledu.entity.Question;
import com.ruraledu.entity.Student;
import com.ruraledu.exception.ApiException;
import com.ruraledu.repository.AiPracticeQuestionRepository;
import com.ruraledu.repository.AiPracticeSessionRepository;
import com.ruraledu.repository.LessonRepository;
import com.ruraledu.repository.PointsTransactionRepository;
import com.ruraledu.repository.QuestionRepository;
import com.ruraledu.repository.StudentRepository;
import com.ruraledu.util.SupportedLanguages;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Generates AI practice MCQs with Gemini (with offline question fallback), stores them
 * server-side so answers stay hidden, and validates submissions to award practice points.
 */
@Service
public class AiPracticeService {

    public static final int DEFAULT_QUESTION_COUNT = 3;
    public static final int POINTS_PER_PRACTICE_ANSWER = 5;
    private static final Set<String> VALID_OPTIONS = Set.of("A", "B", "C", "D");

    private final StudentRepository studentRepository;
    private final LessonRepository lessonRepository;
    private final QuestionRepository questionRepository;
    private final TopicAnalysisService topicAnalysisService;
    private final GeminiClient geminiClient;
    private final AiPracticeSessionRepository sessionRepository;
    private final AiPracticeQuestionRepository practiceQuestionRepository;
    private final PointsTransactionRepository pointsTransactionRepository;
    private final ObjectMapper objectMapper;

    public AiPracticeService(
            StudentRepository studentRepository,
            LessonRepository lessonRepository,
            QuestionRepository questionRepository,
            TopicAnalysisService topicAnalysisService,
            GeminiClient geminiClient,
            AiPracticeSessionRepository sessionRepository,
            AiPracticeQuestionRepository practiceQuestionRepository,
            PointsTransactionRepository pointsTransactionRepository,
            ObjectMapper objectMapper) {
        this.studentRepository = studentRepository;
        this.lessonRepository = lessonRepository;
        this.questionRepository = questionRepository;
        this.topicAnalysisService = topicAnalysisService;
        this.geminiClient = geminiClient;
        this.sessionRepository = sessionRepository;
        this.practiceQuestionRepository = practiceQuestionRepository;
        this.pointsTransactionRepository = pointsTransactionRepository;
        this.objectMapper = objectMapper;
    }

    @Transactional
    public AiPracticeQuizDto generatePractice(Long studentId, AiPracticeRequest request) {
        Student student = studentRepository.findById(studentId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Student account not found."));

        int count = request != null && request.questionCount() != null
                ? request.questionCount()
                : DEFAULT_QUESTION_COUNT;
        String requestedTopic = request != null && request.topic() != null ? request.topic().trim() : "";
        String difficulty = request != null && request.difficulty() != null && !request.difficulty().isBlank()
                ? request.difficulty().trim().toUpperCase(Locale.ROOT)
                : "MIXED";
        String customFocus = request != null && request.customFocus() != null ? request.customFocus().trim() : "";
        String language = request != null && request.language() != null && !request.language().isBlank()
                ? SupportedLanguages.normalize(request.language())
                : SupportedLanguages.normalize(student.getPreferredLanguage());

        TopicAnalysisDto analysis = topicAnalysisService.analyzeStudentTopics(studentId);
        List<Lesson> gradeLessons = lessonRepository.findByGradeWithSubject(student.getGrade());
        TopicContext context = resolveTopicContext(requestedTopic, analysis, gradeLessons);

        String poweredBy;
        List<GeneratedItem> items;

        if (geminiClient.isConfigured()) {
            String prompt = buildPrompt(student, context, count, difficulty, customFocus, language, analysis.recentMistakes());
            String jsonText = geminiClient.generateJsonContent(prompt);
            items = parseGeneratedItems(jsonText, count);
            poweredBy = "GEMINI";
        } else {
            items = buildOfflinePracticeItems(context, gradeLessons, count);
            poweredBy = "OFFLINE_PRACTICE";
        }

        AiPracticeSession session = new AiPracticeSession();
        session.setStudent(student);
        session.setSubjectName(context.subjectName());
        session.setTopic(context.topic());
        session.setGrade(student.getGrade());
        session.setPoweredBy(poweredBy);
        session.setTotalQuestions(items.size());
        AiPracticeSession savedSession = sessionRepository.save(session);

        List<AiPracticeQuestion> questionEntities = new ArrayList<>(items.size());
        for (GeneratedItem item : items) {
            AiPracticeQuestion q = new AiPracticeQuestion();
            q.setSession(savedSession);
            q.setQuestionText(item.questionText());
            q.setOptionA(item.optionA());
            q.setOptionB(item.optionB());
            q.setOptionC(item.optionC());
            q.setOptionD(item.optionD());
            q.setCorrectOption(item.correctOption());
            q.setExplanation(item.explanation());
            questionEntities.add(q);
        }
        List<AiPracticeQuestion> savedQuestions = practiceQuestionRepository.saveAll(questionEntities);

        List<QuizQuestionDto> questionDtos = savedQuestions.stream()
                .map(q -> new QuizQuestionDto(
                        q.getId(),
                        context.topic(),
                        q.getQuestionText(),
                        q.getOptionA(),
                        q.getOptionB(),
                        q.getOptionC(),
                        q.getOptionD(),
                        difficulty))
                .toList();

        return new AiPracticeQuizDto(
                savedSession.getId(),
                context.subjectName(),
                context.topic(),
                student.getGrade(),
                language,
                poweredBy,
                questionDtos
        );
    }

    @Transactional
    public AiPracticeResultDto submitPractice(Long studentId, Long sessionId, SubmitQuizRequest request) {
        AiPracticeSession session = sessionRepository.findByIdAndStudentId(sessionId, studentId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Practice session not found."));

        if (Boolean.TRUE.equals(session.getCompleted())) {
            throw new ApiException(HttpStatus.CONFLICT, "This practice set has already been submitted.");
        }

        List<AiPracticeQuestion> questions = practiceQuestionRepository.findBySessionIdOrderByIdAsc(sessionId);
        if (questions.isEmpty()) {
            throw new ApiException(HttpStatus.NOT_FOUND, "No questions found for this practice session.");
        }

        Set<Long> expectedIds = questions.stream().map(AiPracticeQuestion::getId).collect(Collectors.toSet());
        Map<Long, String> submitted = SubmissionValidator.validateAndMap(expectedIds, request.answers());

        int score = 0;
        List<QuestionFeedbackDto> feedback = new ArrayList<>(questions.size());
        for (AiPracticeQuestion q : questions) {
            String selected = submitted.get(q.getId());
            boolean correct = q.getCorrectOption().equalsIgnoreCase(selected);
            if (correct) {
                score++;
            }
            feedback.add(new QuestionFeedbackDto(
                    q.getId(),
                    q.getQuestionText(),
                    selected,
                    q.getCorrectOption(),
                    correct,
                    q.getExplanation()
            ));
        }

        int totalQuestions = questions.size();
        int pointsEarned = score * POINTS_PER_PRACTICE_ANSWER;
        Instant completedAt = Instant.now();

        session.setCompleted(true);
        session.setScore(score);
        session.setPointsEarned(pointsEarned);
        session.setCompletedAt(completedAt);
        sessionRepository.save(session);

        Student student = studentRepository.findById(studentId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Student account not found."));
        if (pointsEarned > 0) {
            student.setTotalPoints(student.getTotalPoints() + pointsEarned);
            studentRepository.save(student);

            PointsTransaction tx = new PointsTransaction();
            tx.setStudent(student);
            tx.setPointsDelta(pointsEarned);
            tx.setReason("AI Practice: " + session.getTopic() + " (" + score + "/" + totalQuestions + ")");
            pointsTransactionRepository.save(tx);
        }

        int scorePercent = (int) Math.round((score * 100.0) / totalQuestions);
        return new AiPracticeResultDto(
                session.getId(),
                session.getSubjectName(),
                session.getTopic(),
                score,
                totalQuestions,
                scorePercent,
                pointsEarned,
                student.getTotalPoints(),
                completedAt,
                feedback
        );
    }

    private TopicContext resolveTopicContext(
            String requestedTopic,
            TopicAnalysisDto analysis,
            List<Lesson> gradeLessons) {
        if (!requestedTopic.isBlank()) {
            for (TopicPerformanceDto t : analysis.topics()) {
                if (t.topic().equalsIgnoreCase(requestedTopic)) {
                    return new TopicContext(t.topic(), t.subjectName(), t.lessonId());
                }
            }
            for (Lesson l : gradeLessons) {
                if (l.getTopic().equalsIgnoreCase(requestedTopic)) {
                    return new TopicContext(l.getTopic(), l.getSubject().getName(), l.getId());
                }
            }
            return new TopicContext(requestedTopic, "General", null);
        }

        if (!analysis.weakTopics().isEmpty()) {
            TopicPerformanceDto weakest = analysis.weakTopics().get(0);
            return new TopicContext(weakest.topic(), weakest.subjectName(), weakest.lessonId());
        }
        if (!gradeLessons.isEmpty()) {
            Lesson first = gradeLessons.get(0);
            return new TopicContext(first.getTopic(), first.getSubject().getName(), first.getId());
        }
        return new TopicContext("Core Concepts", "General", null);
    }

    private String buildPrompt(
            Student student,
            TopicContext context,
            int count,
            String difficulty,
            String customFocus,
            String language,
            List<MistakeSummaryDto> recentMistakes) {
        StringBuilder sb = new StringBuilder();
        sb.append("Generate ").append(count).append(" original multiple-choice practice questions for a Class ")
                .append(student.getGrade()).append(" student.\n");
        sb.append("Subject: ").append(context.subjectName()).append("\n");
        sb.append("Topic: ").append(context.topic()).append("\n");
        sb.append("Difficulty level: ").append(difficulty).append("\n");
        if (!customFocus.isBlank()) {
            sb.append("Custom student instruction / question style: ").append(customFocus).append("\n");
        }
        sb.append("Write questions, options, and explanations in ")
                .append(SupportedLanguages.promptInstruction(language))
                .append(", suitable for rural school students in Classes 5-10.\n");

        List<MistakeSummaryDto> topicMistakes = recentMistakes.stream()
                .filter(m -> m.topic().equalsIgnoreCase(context.topic()))
                .limit(3)
                .toList();
        if (!topicMistakes.isEmpty()) {
            sb.append("Focus practice on areas related to these past mistakes:\n");
            for (MistakeSummaryDto m : topicMistakes) {
                sb.append("- ").append(m.questionText()).append("\n");
            }
        }

        sb.append("\nRespond ONLY with valid JSON matching this schema:\n");
        sb.append("{\n");
        sb.append("  \"questions\": [\n");
        sb.append("    {\n");
        sb.append("      \"questionText\": \"...\",\n");
        sb.append("      \"optionA\": \"...\",\n");
        sb.append("      \"optionB\": \"...\",\n");
        sb.append("      \"optionC\": \"...\",\n");
        sb.append("      \"optionD\": \"...\",\n");
        sb.append("      \"correctOption\": \"A\",\n");
        sb.append("      \"explanation\": \"1-2 sentence explanation\"\n");
        sb.append("    }\n");
        sb.append("  ]\n");
        sb.append("}\n");
        return sb.toString();
    }

    private List<GeneratedItem> parseGeneratedItems(String jsonText, int expectedCount) {
        try {
            JsonNode root = objectMapper.readTree(jsonText);
            JsonNode array = root.isArray() ? root : root.path("questions");
            if (!array.isArray() || array.isEmpty()) {
                throw new ApiException(HttpStatus.BAD_GATEWAY, "Gemini did not return practice questions.");
            }

            List<GeneratedItem> items = new ArrayList<>();
            for (JsonNode node : array) {
                if (items.size() >= expectedCount) {
                    break;
                }
                String questionText = node.path("questionText").asText("").trim();
                String a = node.path("optionA").asText("").trim();
                String b = node.path("optionB").asText("").trim();
                String c = node.path("optionC").asText("").trim();
                String d = node.path("optionD").asText("").trim();
                String correct = node.path("correctOption").asText("").trim().toUpperCase(Locale.ROOT);
                String explanation = node.path("explanation").asText("").trim();

                if (questionText.isEmpty() || a.isEmpty() || b.isEmpty() || c.isEmpty() || d.isEmpty()
                        || !VALID_OPTIONS.contains(correct)) {
                    continue;
                }
                items.add(new GeneratedItem(questionText, a, b, c, d, correct, explanation));
            }

            if (items.isEmpty()) {
                throw new ApiException(HttpStatus.BAD_GATEWAY, "Gemini returned invalid question data.");
            }
            return items;
        } catch (ApiException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new ApiException(HttpStatus.BAD_GATEWAY, "Could not parse AI-generated questions.");
        }
    }

    private List<GeneratedItem> buildOfflinePracticeItems(
            TopicContext context,
            List<Lesson> gradeLessons,
            int count) {
        List<GeneratedItem> collected = new ArrayList<>();
        Long primaryLessonId = context.lessonId();
        if (primaryLessonId == null && !gradeLessons.isEmpty()) {
            primaryLessonId = gradeLessons.get(0).getId();
        }
        if (primaryLessonId != null) {
            for (Question q : questionRepository.findByLessonIdOrderByIdAsc(primaryLessonId)) {
                if (collected.size() >= count) {
                    break;
                }
                collected.add(toOfflineItem(q));
            }
        }
        for (Lesson lesson : gradeLessons) {
            if (collected.size() >= count) {
                break;
            }
            if (lesson.getId().equals(primaryLessonId)) {
                continue;
            }
            for (Question q : questionRepository.findByLessonIdOrderByIdAsc(lesson.getId())) {
                if (collected.size() >= count) {
                    break;
                }
                collected.add(toOfflineItem(q));
            }
        }
        if (!collected.isEmpty()) {
            return collected;
        }
        return List.of(new GeneratedItem(
                "Which habit helps master " + context.topic() + "?",
                "Skipping steps quickly",
                "Practicing step-by-step examples",
                "Memorizing without understanding",
                "Avoiding quizzes",
                "B",
                "Step-by-step practice builds lasting understanding."
        ));
    }

    private GeneratedItem toOfflineItem(Question q) {
        return new GeneratedItem(
                "[Practice] " + q.getQuestionText(),
                q.getOptionA(),
                q.getOptionB(),
                q.getOptionC(),
                q.getOptionD(),
                q.getCorrectOption(),
                q.getExplanation());
    }

    private record TopicContext(String topic, String subjectName, Long lessonId) {
    }

    private record GeneratedItem(
            String questionText,
            String optionA,
            String optionB,
            String optionC,
            String optionD,
            String correctOption,
            String explanation) {
    }
}
