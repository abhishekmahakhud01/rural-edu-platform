package com.ruraledu.service;

import com.ruraledu.dto.LearningHistoryDto;
import com.ruraledu.dto.LearningHistoryDto.AttemptHistoryItemDto;
import com.ruraledu.dto.QuizResultDto;
import com.ruraledu.dto.QuizResultDto.QuestionFeedbackDto;
import com.ruraledu.entity.Answer;
import com.ruraledu.entity.Lesson;
import com.ruraledu.entity.Question;
import com.ruraledu.entity.QuizAttempt;
import com.ruraledu.entity.Student;
import com.ruraledu.exception.ApiException;
import com.ruraledu.repository.AnswerRepository;
import com.ruraledu.repository.QuizAttemptRepository;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ProgressService {

    private final QuizAttemptRepository quizAttemptRepository;
    private final AnswerRepository answerRepository;

    public ProgressService(
            QuizAttemptRepository quizAttemptRepository,
            AnswerRepository answerRepository) {
        this.quizAttemptRepository = quizAttemptRepository;
        this.answerRepository = answerRepository;
    }

    @Transactional(readOnly = true)
    public LearningHistoryDto getLearningHistory(Long studentId) {
        List<QuizAttempt> attempts = quizAttemptRepository
                .findByStudentIdWithLessonAndSubjectOrderByCompletedAtDesc(studentId);

        Set<Long> completedLessonIds = new HashSet<>();
        double totalPercent = 0.0;

        List<AttemptHistoryItemDto> items = attempts.stream().map(attempt -> {
            Lesson lesson = attempt.getLesson();
            completedLessonIds.add(lesson.getId());
            int percent = calculatePercent(attempt.getScore(), attempt.getTotalQuestions());
            return new AttemptHistoryItemDto(
                    attempt.getId(),
                    lesson.getId(),
                    lesson.getTitle(),
                    lesson.getSubject().getName(),
                    lesson.getGrade(),
                    lesson.getTopic(),
                    attempt.getScore(),
                    attempt.getTotalQuestions(),
                    percent,
                    attempt.getPointsEarned(),
                    attempt.getCompletedAt()
            );
        }).toList();

        for (AttemptHistoryItemDto item : items) {
            totalPercent += item.scorePercent();
        }
        int averageScorePercent = items.isEmpty() ? 0 : (int) Math.round(totalPercent / items.size());

        return new LearningHistoryDto(
                items.size(),
                completedLessonIds.size(),
                averageScorePercent,
                items
        );
    }

    @Transactional(readOnly = true)
    public QuizResultDto getAttemptDetails(Long studentId, Long attemptId) {
        QuizAttempt attempt = quizAttemptRepository
                .findByIdAndStudentIdWithLessonAndSubject(attemptId, studentId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Quiz attempt not found."));

        List<Answer> answers = answerRepository.findByAttemptIdWithQuestionOrderByQuestionIdAsc(attemptId);
        List<QuestionFeedbackDto> feedback = answers.stream().map(answer -> {
            Question q = answer.getQuestion();
            return new QuestionFeedbackDto(
                    q.getId(),
                    q.getQuestionText(),
                    answer.getSelectedOption(),
                    q.getCorrectOption(),
                    Boolean.TRUE.equals(answer.getIsCorrect()),
                    q.getExplanation()
            );
        }).toList();

        Lesson lesson = attempt.getLesson();
        Student student = attempt.getStudent();
        int totalPoints = student != null ? student.getTotalPoints() : 0;
        int currentStreak = student != null ? student.getCurrentStreak() : 0;
        int longestStreak = student != null ? student.getLongestStreak() : 0;

        return new QuizResultDto(
                attempt.getId(),
                lesson.getId(),
                lesson.getTitle(),
                lesson.getSubject().getName(),
                lesson.getTopic(),
                attempt.getScore(),
                attempt.getTotalQuestions(),
                calculatePercent(attempt.getScore(), attempt.getTotalQuestions()),
                attempt.getPointsEarned(),
                totalPoints,
                currentStreak,
                longestStreak,
                List.of(),
                attempt.getCompletedAt(),
                feedback
        );
    }

    private int calculatePercent(int score, int totalQuestions) {
        if (totalQuestions <= 0) {
            return 0;
        }
        return (int) Math.round((score * 100.0) / totalQuestions);
    }
}
