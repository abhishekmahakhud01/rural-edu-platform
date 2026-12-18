package com.ruraledu.service;

import com.ruraledu.dto.CreateLessonRequest;
import com.ruraledu.dto.CreateQuestionRequest;
import com.ruraledu.dto.TeacherDashboardDto;
import com.ruraledu.dto.TeacherDashboardDto.TeacherStudentProgressDto;
import com.ruraledu.dto.TeacherDashboardDto.TeacherWeakTopicDto;
import com.ruraledu.dto.TeacherLessonDto;
import com.ruraledu.dto.TeacherQuestionDto;
import com.ruraledu.entity.Answer;
import com.ruraledu.entity.Lesson;
import com.ruraledu.entity.Question;
import com.ruraledu.entity.Student;
import com.ruraledu.entity.Subject;
import com.ruraledu.exception.ApiException;
import com.ruraledu.repository.AnswerRepository;
import com.ruraledu.repository.LessonRepository;
import com.ruraledu.repository.QuestionRepository;
import com.ruraledu.repository.QuizAttemptRepository;
import com.ruraledu.repository.StudentRepository;
import com.ruraledu.repository.SubjectRepository;
import com.ruraledu.util.UserRoles;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Provides class-wide analytics and custom lesson/question authoring for teachers.
 */
@Service
public class TeacherService {

    private final StudentRepository studentRepository;
    private final SubjectRepository subjectRepository;
    private final LessonRepository lessonRepository;
    private final QuestionRepository questionRepository;
    private final QuizAttemptRepository quizAttemptRepository;
    private final AnswerRepository answerRepository;

    public TeacherService(
            StudentRepository studentRepository,
            SubjectRepository subjectRepository,
            LessonRepository lessonRepository,
            QuestionRepository questionRepository,
            QuizAttemptRepository quizAttemptRepository,
            AnswerRepository answerRepository) {
        this.studentRepository = studentRepository;
        this.subjectRepository = subjectRepository;
        this.lessonRepository = lessonRepository;
        this.questionRepository = questionRepository;
        this.quizAttemptRepository = quizAttemptRepository;
        this.answerRepository = answerRepository;
    }

    @Transactional(readOnly = true)
    public TeacherDashboardDto getDashboard(Integer grade) {
        validateOptionalGrade(grade);

        List<Student> students = grade != null
                ? studentRepository.findByRoleAndGradeOrderByTotalPointsDescCreatedAtAsc(UserRoles.STUDENT, grade)
                : studentRepository.findByRoleOrderByTotalPointsDescCreatedAtAsc(UserRoles.STUDENT);

        long totalLessons = grade != null ? lessonRepository.countByGrade(grade) : lessonRepository.count();
        long totalQuestions = questionRepository.count();

        if (students.isEmpty()) {
            return new TeacherDashboardDto(grade, 0L, totalLessons, totalQuestions, 0L, 0, List.of(), List.of());
        }

        List<Long> studentIds = students.stream().map(Student::getId).toList();
        Map<Long, Long> attemptCounts = loadAttemptCounts(studentIds);
        List<Answer> answers = answerRepository.findByStudentIdsWithQuestionLessonAndSubject(studentIds);

        return buildDashboardDto(grade, students, attemptCounts, answers, totalLessons, totalQuestions);
    }

    @Transactional(readOnly = true)
    public List<TeacherLessonDto> listLessons(Integer grade, Long subjectId) {
        validateOptionalGrade(grade);

        List<Lesson> lessons;
        if (grade != null && subjectId != null) {
            lessons = lessonRepository.findByGradeAndSubjectIdWithSubject(grade, subjectId);
        } else if (grade != null) {
            lessons = lessonRepository.findByGradeWithSubject(grade);
        } else {
            lessons = lessonRepository.findAllWithSubjectOrderByGradeAndOrderIndex().stream()
                    .filter(l -> subjectId == null || l.getSubject().getId().equals(subjectId))
                    .toList();
        }

        Map<Long, Long> questionCounts = loadQuestionCounts();
        return lessons.stream()
                .map(lesson -> TeacherLessonDto.from(lesson, questionCounts.getOrDefault(lesson.getId(), 0L)))
                .toList();
    }

    @Transactional
    public TeacherLessonDto createLesson(CreateLessonRequest request) {
        Subject subject = subjectRepository.findById(request.subjectId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Subject not found."));

        String cleanTitle = request.title().trim();
        if (lessonRepository.existsBySubjectIdAndGradeAndTitleIgnoreCase(subject.getId(), request.grade(), cleanTitle)) {
            throw new ApiException(
                    HttpStatus.CONFLICT,
                    "A lesson with this title already exists for Class " + request.grade() + " in " + subject.getName() + ".");
        }

        Integer maxOrder = lessonRepository.findMaxOrderIndexBySubjectIdAndGrade(subject.getId(), request.grade());
        int nextOrder = (maxOrder != null ? maxOrder : 0) + 1;

        Lesson lesson = new Lesson();
        lesson.setSubject(subject);
        lesson.setGrade(request.grade());
        lesson.setTitle(cleanTitle);
        lesson.setTopic(request.topic().trim());
        lesson.setSummary(request.summary() != null && !request.summary().isBlank() ? request.summary().trim() : null);
        lesson.setContent(request.content().trim());
        lesson.setOrderIndex(nextOrder);

        Lesson savedLesson = lessonRepository.save(lesson);

        long savedQuestionsCount = 0L;
        if (request.questions() != null && !request.questions().isEmpty()) {
            List<Question> toSave = new ArrayList<>(request.questions().size());
            for (CreateQuestionRequest qReq : request.questions()) {
                toSave.add(buildQuestionEntity(savedLesson, qReq));
            }
            savedQuestionsCount = questionRepository.saveAll(toSave).size();
        }

        return TeacherLessonDto.from(savedLesson, savedQuestionsCount);
    }

    @Transactional
    public TeacherQuestionDto addQuestionToLesson(Long lessonId, CreateQuestionRequest request) {
        Lesson lesson = lessonRepository.findByIdWithSubject(lessonId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Lesson not found."));

        Question question = buildQuestionEntity(lesson, request);
        Question saved = questionRepository.save(question);
        return TeacherQuestionDto.from(saved);
    }

    private Question buildQuestionEntity(Lesson lesson, CreateQuestionRequest request) {
        String topic = (request.topic() != null && !request.topic().isBlank())
                ? request.topic().trim()
                : lesson.getTopic();
        String difficulty = (request.difficulty() != null && !request.difficulty().isBlank())
                ? request.difficulty().trim().toUpperCase(Locale.ROOT)
                : "MEDIUM";

        Question question = new Question();
        question.setLesson(lesson);
        question.setTopic(topic);
        question.setQuestionText(request.questionText().trim());
        question.setOptionA(request.optionA().trim());
        question.setOptionB(request.optionB().trim());
        question.setOptionC(request.optionC().trim());
        question.setOptionD(request.optionD().trim());
        question.setCorrectOption(request.correctOption().trim().toUpperCase(Locale.ROOT));
        question.setExplanation(
                request.explanation() != null && !request.explanation().isBlank()
                        ? request.explanation().trim()
                        : null);
        question.setDifficulty(difficulty);
        return question;
    }

    private Map<Long, Long> loadAttemptCounts(List<Long> studentIds) {
        Map<Long, Long> counts = new HashMap<>();
        for (Object[] row : quizAttemptRepository.countAttemptsByStudentIds(studentIds)) {
            counts.put(((Number) row[0]).longValue(), ((Number) row[1]).longValue());
        }
        return counts;
    }

    private Map<Long, Long> loadQuestionCounts() {
        Map<Long, Long> counts = new HashMap<>();
        for (Object[] row : questionRepository.countQuestionsGroupedByLessonId()) {
            counts.put(((Number) row[0]).longValue(), ((Number) row[1]).longValue());
        }
        return counts;
    }

    private TeacherDashboardDto buildDashboardDto(
            Integer grade,
            List<Student> students,
            Map<Long, Long> attemptCounts,
            List<Answer> answers,
            long totalLessons,
            long totalQuestions) {

        Map<Long, int[]> studentAnswerTotals = new HashMap<>();
        Map<Long, Map<String, int[]>> studentTopicTotals = new HashMap<>();
        Map<String, ClassTopicAccumulator> classTopicMap = new LinkedHashMap<>();

        int totalCorrectAll = 0;
        for (Answer answer : answers) {
            Long studentId = answer.getAttempt().getStudent().getId();
            Question question = answer.getQuestion();
            Lesson lesson = question.getLesson();
            String subjectName = lesson.getSubject().getName();
            String topic = question.getTopic();
            boolean correct = Boolean.TRUE.equals(answer.getIsCorrect());

            if (correct) {
                totalCorrectAll++;
            }

            int[] stCounts = studentAnswerTotals.computeIfAbsent(studentId, k -> new int[2]);
            stCounts[0]++;
            if (correct) {
                stCounts[1]++;
            }

            int[] stTopicCounts = studentTopicTotals
                    .computeIfAbsent(studentId, k -> new LinkedHashMap<>())
                    .computeIfAbsent(topic, k -> new int[2]);
            stTopicCounts[0]++;
            if (correct) {
                stTopicCounts[1]++;
            }

            String classKey = subjectName + "::" + topic;
            ClassTopicAccumulator acc = classTopicMap.computeIfAbsent(
                    classKey, k -> new ClassTopicAccumulator(subjectName, topic, lesson.getId(), lesson.getTitle()));
            acc.total++;
            if (correct) {
                acc.correct++;
            }
        }

        List<TeacherStudentProgressDto> studentDtos = new ArrayList<>(students.size());
        for (Student student : students) {
            int[] totals = studentAnswerTotals.getOrDefault(student.getId(), new int[]{0, 0});
            int accuracy = totals[0] == 0 ? 0 : (int) Math.round((totals[1] * 100.0) / totals[0]);

            int weakCount = 0;
            String topWeakTopic = null;
            int lowestAcc = 101;
            Map<String, int[]> topics = studentTopicTotals.getOrDefault(student.getId(), Map.of());
            for (Map.Entry<String, int[]> entry : topics.entrySet()) {
                int[] counts = entry.getValue();
                int topicAcc = counts[0] == 0 ? 0 : (int) Math.round((counts[1] * 100.0) / counts[0]);
                if ("WEAK".equals(TopicAnalysisService.classifyStatus(topicAcc))) {
                    weakCount++;
                    if (topicAcc < lowestAcc) {
                        lowestAcc = topicAcc;
                        topWeakTopic = entry.getKey();
                    }
                }
            }

            studentDtos.add(new TeacherStudentProgressDto(
                    student.getId(),
                    student.getFullName(),
                    student.getEmail(),
                    student.getGrade(),
                    student.getTotalPoints(),
                    student.getCurrentStreak(),
                    attemptCounts.getOrDefault(student.getId(), 0L),
                    accuracy,
                    weakCount,
                    topWeakTopic
            ));
        }

        List<TeacherWeakTopicDto> classTopics = classTopicMap.values().stream()
                .map(ClassTopicAccumulator::toDto)
                .sorted(Comparator.comparingInt(TeacherWeakTopicDto::accuracyPercent)
                        .thenComparing(TeacherWeakTopicDto::topic))
                .toList();

        long totalAttempts = attemptCounts.values().stream().mapToLong(Long::longValue).sum();
        int classAverageAccuracy = answers.isEmpty()
                ? 0
                : (int) Math.round((totalCorrectAll * 100.0) / answers.size());

        return new TeacherDashboardDto(
                grade,
                students.size(),
                totalLessons,
                totalQuestions,
                totalAttempts,
                classAverageAccuracy,
                studentDtos,
                classTopics
        );
    }

    private void validateOptionalGrade(Integer grade) {
        if (grade != null && (grade < 5 || grade > 10)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Class (grade) must be between 5 and 10.");
        }
    }

    private static final class ClassTopicAccumulator {
        private final String subjectName;
        private final String topic;
        private final Long lessonId;
        private final String lessonTitle;
        private int total;
        private int correct;

        private ClassTopicAccumulator(String subjectName, String topic, Long lessonId, String lessonTitle) {
            this.subjectName = subjectName;
            this.topic = topic;
            this.lessonId = lessonId;
            this.lessonTitle = lessonTitle;
        }

        private TeacherWeakTopicDto toDto() {
            int accuracy = total == 0 ? 0 : (int) Math.round((correct * 100.0) / total);
            return new TeacherWeakTopicDto(
                    subjectName,
                    topic,
                    lessonId,
                    lessonTitle,
                    total,
                    correct,
                    accuracy,
                    TopicAnalysisService.classifyStatus(accuracy)
            );
        }
    }
}
