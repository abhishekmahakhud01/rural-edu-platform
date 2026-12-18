package com.ruraledu.service;

import com.ruraledu.dto.BadgeDto;
import com.ruraledu.dto.RewardsSummaryDto;
import com.ruraledu.dto.RewardsSummaryDto.BadgeProgressDto;
import com.ruraledu.dto.RewardsSummaryDto.PointsHistoryItemDto;
import com.ruraledu.entity.Badge;
import com.ruraledu.entity.Lesson;
import com.ruraledu.entity.PointsTransaction;
import com.ruraledu.entity.QuizAttempt;
import com.ruraledu.entity.Student;
import com.ruraledu.entity.StudentBadge;
import com.ruraledu.exception.ApiException;
import com.ruraledu.repository.BadgeRepository;
import com.ruraledu.repository.PointsTransactionRepository;
import com.ruraledu.repository.QuizAttemptRepository;
import com.ruraledu.repository.StudentBadgeRepository;
import com.ruraledu.repository.StudentRepository;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Awards points, updates daily learning streaks, and evaluates achievement badge rules.
 */
@Service
public class GamificationService {

    public static final int POINTS_PER_CORRECT_ANSWER = 10;
    public static final int COMPLETION_BONUS_POINTS = 5;
    public static final int PERFECT_SCORE_BONUS_POINTS = 10;

    private final StudentRepository studentRepository;
    private final QuizAttemptRepository quizAttemptRepository;
    private final PointsTransactionRepository pointsTransactionRepository;
    private final BadgeRepository badgeRepository;
    private final StudentBadgeRepository studentBadgeRepository;
    private final Clock clock;

    @Autowired
    public GamificationService(
            StudentRepository studentRepository,
            QuizAttemptRepository quizAttemptRepository,
            PointsTransactionRepository pointsTransactionRepository,
            BadgeRepository badgeRepository,
            StudentBadgeRepository studentBadgeRepository) {
        this(studentRepository, quizAttemptRepository, pointsTransactionRepository,
                badgeRepository, studentBadgeRepository, Clock.systemUTC());
    }

    GamificationService(
            StudentRepository studentRepository,
            QuizAttemptRepository quizAttemptRepository,
            PointsTransactionRepository pointsTransactionRepository,
            BadgeRepository badgeRepository,
            StudentBadgeRepository studentBadgeRepository,
            Clock clock) {
        this.studentRepository = studentRepository;
        this.quizAttemptRepository = quizAttemptRepository;
        this.pointsTransactionRepository = pointsTransactionRepository;
        this.badgeRepository = badgeRepository;
        this.studentBadgeRepository = studentBadgeRepository;
        this.clock = clock;
    }

    public record RewardOutcome(
            int pointsEarned,
            int totalPoints,
            int currentStreak,
            int longestStreak,
            List<BadgeDto> newlyEarnedBadges
    ) {
    }

    @Transactional
    public RewardOutcome awardQuizRewards(Student student, QuizAttempt attempt, Lesson lesson) {
        int score = attempt.getScore();
        int totalQuestions = attempt.getTotalQuestions();
        boolean isPerfect = totalQuestions > 0 && score == totalQuestions;

        int pointsEarned = (score * POINTS_PER_CORRECT_ANSWER)
                + COMPLETION_BONUS_POINTS
                + (isPerfect ? PERFECT_SCORE_BONUS_POINTS : 0);

        attempt.setPointsEarned(pointsEarned);
        quizAttemptRepository.save(attempt);

        int updatedTotalPoints = student.getTotalPoints() + pointsEarned;
        student.setTotalPoints(updatedTotalPoints);
        updateDailyStreak(student, LocalDate.now(clock));
        studentRepository.save(student);

        PointsTransaction tx = new PointsTransaction();
        tx.setStudent(student);
        tx.setAttempt(attempt);
        tx.setPointsDelta(pointsEarned);
        tx.setReason("Quiz: " + lesson.getTitle() + " (" + score + "/" + totalQuestions + ")");
        pointsTransactionRepository.save(tx);

        List<BadgeDto> newlyEarned = unlockEligibleBadges(student);

        return new RewardOutcome(
                pointsEarned,
                student.getTotalPoints(),
                student.getCurrentStreak(),
                student.getLongestStreak(),
                newlyEarned
        );
    }

    @Transactional(readOnly = true)
    public RewardsSummaryDto getRewardsSummary(Long studentId) {
        Student student = studentRepository.findById(studentId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Student account not found."));

        List<Badge> allBadges = badgeRepository.findAll().stream()
                .sorted(Comparator.comparing(Badge::getId))
                .toList();

        List<StudentBadge> earnedBadges = studentBadgeRepository
                .findByStudentIdWithBadgeOrderByEarnedAtDesc(studentId);
        Map<Long, Instant> earnedAtByBadgeId = new HashMap<>();
        for (StudentBadge sb : earnedBadges) {
            earnedAtByBadgeId.put(sb.getBadge().getId(), sb.getEarnedAt());
        }

        List<BadgeProgressDto> badgeDtos = allBadges.stream()
                .map(badge -> new BadgeProgressDto(
                        badge.getId(),
                        badge.getCode(),
                        badge.getName(),
                        badge.getDescription(),
                        badge.getRuleType(),
                        badge.getThreshold(),
                        badge.getIcon(),
                        earnedAtByBadgeId.containsKey(badge.getId()),
                        earnedAtByBadgeId.get(badge.getId())
                ))
                .toList();

        List<PointsHistoryItemDto> pointsHistory = pointsTransactionRepository
                .findByStudentIdOrderByCreatedAtDesc(studentId)
                .stream()
                .limit(20)
                .map(tx -> new PointsHistoryItemDto(
                        tx.getId(),
                        tx.getPointsDelta(),
                        tx.getReason(),
                        tx.getCreatedAt()
                ))
                .toList();

        return new RewardsSummaryDto(
                student.getTotalPoints(),
                student.getCurrentStreak(),
                student.getLongestStreak(),
                student.getLastActivityDate(),
                earnedAtByBadgeId.size(),
                allBadges.size(),
                badgeDtos,
                pointsHistory
        );
    }

    private void updateDailyStreak(Student student, LocalDate today) {
        LocalDate lastDate = student.getLastActivityDate();
        int nextStreak;
        if (lastDate == null) {
            nextStreak = 1;
        } else if (lastDate.equals(today)) {
            nextStreak = Math.max(1, student.getCurrentStreak());
        } else if (lastDate.equals(today.minusDays(1))) {
            nextStreak = student.getCurrentStreak() + 1;
        } else {
            nextStreak = 1;
        }
        student.setCurrentStreak(nextStreak);
        student.setLongestStreak(Math.max(student.getLongestStreak(), nextStreak));
        student.setLastActivityDate(today);
    }

    private List<BadgeDto> unlockEligibleBadges(Student student) {
        long quizzesCompleted = quizAttemptRepository.countByStudentId(student.getId());
        long perfectQuizzes = quizAttemptRepository.countPerfectAttemptsByStudentId(student.getId());

        Map<Long, StudentBadge> earnedMap = new HashMap<>();
        for (StudentBadge sb : studentBadgeRepository.findByStudentIdWithBadgeOrderByEarnedAtDesc(student.getId())) {
            earnedMap.put(sb.getBadge().getId(), sb);
        }

        List<Badge> allBadges = badgeRepository.findAll().stream()
                .sorted(Comparator.comparing(Badge::getId))
                .toList();

        List<BadgeDto> newlyEarned = new ArrayList<>();
        List<StudentBadge> toSave = new ArrayList<>();

        for (Badge badge : allBadges) {
            if (earnedMap.containsKey(badge.getId())) {
                continue;
            }
            if (satisfiesRule(badge, quizzesCompleted, perfectQuizzes, student.getTotalPoints(), student.getLongestStreak())) {
                StudentBadge sb = new StudentBadge();
                sb.setStudent(student);
                sb.setBadge(badge);
                toSave.add(sb);
                newlyEarned.add(BadgeDto.from(badge));
            }
        }

        if (!toSave.isEmpty()) {
            studentBadgeRepository.saveAll(toSave);
        }
        return newlyEarned;
    }

    private boolean satisfiesRule(
            Badge badge,
            long quizzesCompleted,
            long perfectQuizzes,
            int totalPoints,
            int longestStreak) {
        return switch (badge.getRuleType()) {
            case "QUIZZES_COMPLETED" -> quizzesCompleted >= badge.getThreshold();
            case "PERFECT_QUIZZES" -> perfectQuizzes >= badge.getThreshold();
            case "TOTAL_POINTS" -> totalPoints >= badge.getThreshold();
            case "STREAK_DAYS" -> longestStreak >= badge.getThreshold();
            default -> false;
        };
    }
}
