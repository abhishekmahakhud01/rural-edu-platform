package com.ruraledu.service;

import com.ruraledu.dto.DashboardResponse;
import com.ruraledu.dto.DashboardResponse.RecentAttemptDto;
import com.ruraledu.dto.DashboardResponse.SubjectProgressDto;
import com.ruraledu.dto.StudentDto;
import com.ruraledu.entity.Lesson;
import com.ruraledu.entity.QuizAttempt;
import com.ruraledu.entity.Student;
import com.ruraledu.entity.Subject;
import com.ruraledu.exception.ApiException;
import com.ruraledu.repository.LessonRepository;
import com.ruraledu.repository.QuizAttemptRepository;
import com.ruraledu.repository.StudentBadgeRepository;
import com.ruraledu.repository.StudentRepository;
import com.ruraledu.repository.SubjectRepository;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class DashboardService {

    private static final int RECENT_ATTEMPTS_LIMIT = 5;

    private final StudentRepository studentRepository;
    private final SubjectRepository subjectRepository;
    private final LessonRepository lessonRepository;
    private final QuizAttemptRepository quizAttemptRepository;
    private final StudentBadgeRepository studentBadgeRepository;

    public DashboardService(
            StudentRepository studentRepository,
            SubjectRepository subjectRepository,
            LessonRepository lessonRepository,
            QuizAttemptRepository quizAttemptRepository,
            StudentBadgeRepository studentBadgeRepository) {
        this.studentRepository = studentRepository;
        this.subjectRepository = subjectRepository;
        this.lessonRepository = lessonRepository;
        this.quizAttemptRepository = quizAttemptRepository;
        this.studentBadgeRepository = studentBadgeRepository;
    }

    @Transactional(readOnly = true)
    public DashboardResponse getDashboard(Long studentId) {
        Student student = studentRepository.findById(studentId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Student account not found."));

        List<Subject> subjects = subjectRepository.findAll().stream()
                .sorted(Comparator.comparing(Subject::getId))
                .toList();
        List<Lesson> gradeLessons = lessonRepository.findByGradeOrderBySubjectIdAscOrderIndexAsc(student.getGrade());
        List<QuizAttempt> attempts = quizAttemptRepository
                .findByStudentIdWithLessonAndSubjectOrderByCompletedAtDesc(studentId);
        long badgesEarnedCount = studentBadgeRepository.countByStudentId(studentId);

        Set<Long> completedLessonIds = new HashSet<>();
        double totalPercent = 0.0;
        for (QuizAttempt attempt : attempts) {
            completedLessonIds.add(attempt.getLesson().getId());
            if (attempt.getTotalQuestions() > 0) {
                totalPercent += (attempt.getScore() * 100.0) / attempt.getTotalQuestions();
            }
        }

        Map<Long, Integer> totalBySubject = new HashMap<>();
        Map<Long, Integer> completedBySubject = new HashMap<>();
        int completedLessonsInGrade = 0;

        for (Lesson lesson : gradeLessons) {
            Long subjectId = lesson.getSubject().getId();
            totalBySubject.merge(subjectId, 1, Integer::sum);
            if (completedLessonIds.contains(lesson.getId())) {
                completedLessonsInGrade++;
                completedBySubject.merge(subjectId, 1, Integer::sum);
            }
        }

        int totalLessonsInGrade = gradeLessons.size();
        int completionPercent = totalLessonsInGrade == 0
                ? 0
                : (int) Math.round((completedLessonsInGrade * 100.0) / totalLessonsInGrade);
        int averageScorePercent = attempts.isEmpty()
                ? 0
                : (int) Math.round(totalPercent / attempts.size());

        List<SubjectProgressDto> subjectProgress = subjects.stream()
                .map(subject -> new SubjectProgressDto(
                        subject.getId(),
                        subject.getName(),
                        subject.getIcon(),
                        totalBySubject.getOrDefault(subject.getId(), 0),
                        completedBySubject.getOrDefault(subject.getId(), 0)
                ))
                .toList();

        List<RecentAttemptDto> recentAttempts = attempts.stream()
                .limit(RECENT_ATTEMPTS_LIMIT)
                .map(attempt -> new RecentAttemptDto(
                        attempt.getId(),
                        attempt.getLesson().getId(),
                        attempt.getLesson().getTitle(),
                        attempt.getLesson().getSubject().getName(),
                        attempt.getLesson().getTopic(),
                        attempt.getScore(),
                        attempt.getTotalQuestions(),
                        attempt.getPointsEarned(),
                        attempt.getCompletedAt()
                ))
                .toList();

        return new DashboardResponse(
                StudentDto.from(student),
                totalLessonsInGrade,
                completedLessonsInGrade,
                completionPercent,
                attempts.size(),
                averageScorePercent,
                badgesEarnedCount,
                subjectProgress,
                recentAttempts
        );
    }
}
