package com.ruraledu.service;

import com.ruraledu.dto.QuizDto;
import com.ruraledu.dto.QuizQuestionDto;
import com.ruraledu.dto.QuizResultDto;
import com.ruraledu.dto.QuizResultDto.QuestionFeedbackDto;
import com.ruraledu.dto.SubmitQuizRequest;
import com.ruraledu.dto.SubmitQuizRequest.AnswerSubmission;
import com.ruraledu.entity.Answer;
import com.ruraledu.entity.Lesson;
import com.ruraledu.entity.Question;
import com.ruraledu.entity.QuizAttempt;
import com.ruraledu.entity.Student;
import com.ruraledu.exception.ApiException;
import com.ruraledu.repository.AnswerRepository;
import com.ruraledu.repository.LessonRepository;
import com.ruraledu.repository.QuestionRepository;
import com.ruraledu.repository.QuizAttemptRepository;
import com.ruraledu.repository.StudentRepository;
import com.ruraledu.service.GamificationService.RewardOutcome;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class QuizService {

    private final LessonRepository lessonRepository;
    private final QuestionRepository questionRepository;
    private final StudentRepository studentRepository;
    private final QuizAttemptRepository quizAttemptRepository;
    private final AnswerRepository answerRepository;
    private final GamificationService gamificationService;

    public QuizService(
            LessonRepository lessonRepository,
            QuestionRepository questionRepository,
            StudentRepository studentRepository,
            QuizAttemptRepository quizAttemptRepository,
            AnswerRepository answerRepository,
            GamificationService gamificationService) {
        this.lessonRepository = lessonRepository;
        this.questionRepository = questionRepository;
        this.studentRepository = studentRepository;
        this.quizAttemptRepository = quizAttemptRepository;
        this.answerRepository = answerRepository;
        this.gamificationService = gamificationService;
    }

    @Transactional(readOnly = true)
    public QuizDto getQuizForLesson(Long lessonId) {
        Lesson lesson = lessonRepository.findByIdWithSubject(lessonId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Lesson not found."));

        List<Question> questions = questionRepository.findByLessonIdOrderByIdAsc(lessonId);
        if (questions.isEmpty()) {
            throw new ApiException(HttpStatus.NOT_FOUND, "No quiz questions are available for this lesson yet.");
        }

        List<QuizQuestionDto> questionDtos = questions.stream()
                .map(QuizQuestionDto::from)
                .toList();

        return new QuizDto(
                lesson.getId(),
                lesson.getTitle(),
                lesson.getSubject().getName(),
                lesson.getGrade(),
                lesson.getTopic(),
                questionDtos
        );
    }

    @Transactional
    public QuizResultDto submitQuiz(Long studentId, Long lessonId, SubmitQuizRequest request) {
        Student student = studentRepository.findById(studentId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Student account not found."));

        Lesson lesson = lessonRepository.findByIdWithSubject(lessonId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Lesson not found."));

        List<Question> questions = questionRepository.findByLessonIdOrderByIdAsc(lessonId);
        if (questions.isEmpty()) {
            throw new ApiException(HttpStatus.NOT_FOUND, "No quiz questions are available for this lesson yet.");
        }

        Set<Long> expectedIds = questions.stream().map(Question::getId).collect(Collectors.toSet());
        Map<Long, String> submittedByQuestionId = SubmissionValidator.validateAndMap(expectedIds, request.answers());

        int score = 0;
        List<QuestionFeedbackDto> feedback = new ArrayList<>(questions.size());
        List<Answer> answerEntities = new ArrayList<>(questions.size());

        for (Question question : questions) {
            String selected = submittedByQuestionId.get(question.getId());
            boolean correct = question.getCorrectOption().equalsIgnoreCase(selected);
            if (correct) {
                score++;
            }

            Answer answer = new Answer();
            answer.setQuestion(question);
            answer.setSelectedOption(selected);
            answer.setIsCorrect(correct);
            answerEntities.add(answer);

            feedback.add(new QuestionFeedbackDto(
                    question.getId(),
                    question.getQuestionText(),
                    selected,
                    question.getCorrectOption(),
                    correct,
                    question.getExplanation()
            ));
        }

        int totalQuestions = questions.size();
        QuizAttempt attempt = new QuizAttempt();
        attempt.setStudent(student);
        attempt.setLesson(lesson);
        attempt.setScore(score);
        attempt.setTotalQuestions(totalQuestions);
        attempt.setPointsEarned(0);
        QuizAttempt savedAttempt = quizAttemptRepository.save(attempt);

        for (Answer answer : answerEntities) {
            answer.setAttempt(savedAttempt);
        }
        answerRepository.saveAll(answerEntities);

        RewardOutcome rewards = gamificationService.awardQuizRewards(student, savedAttempt, lesson);
        int scorePercent = (int) Math.round((score * 100.0) / totalQuestions);

        return new QuizResultDto(
                savedAttempt.getId(),
                lesson.getId(),
                lesson.getTitle(),
                lesson.getSubject().getName(),
                lesson.getTopic(),
                score,
                totalQuestions,
                scorePercent,
                rewards.pointsEarned(),
                rewards.totalPoints(),
                rewards.currentStreak(),
                rewards.longestStreak(),
                rewards.newlyEarnedBadges(),
                savedAttempt.getCompletedAt(),
                feedback
        );
    }
}
