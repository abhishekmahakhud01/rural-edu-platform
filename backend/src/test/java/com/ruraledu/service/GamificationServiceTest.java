package com.ruraledu.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.when;

import com.ruraledu.dto.RewardsSummaryDto;
import com.ruraledu.entity.Badge;
import com.ruraledu.entity.Lesson;
import com.ruraledu.entity.PointsTransaction;
import com.ruraledu.entity.QuizAttempt;
import com.ruraledu.entity.Student;
import com.ruraledu.entity.StudentBadge;
import com.ruraledu.repository.BadgeRepository;
import com.ruraledu.repository.PointsTransactionRepository;
import com.ruraledu.repository.QuizAttemptRepository;
import com.ruraledu.repository.StudentBadgeRepository;
import com.ruraledu.repository.StudentRepository;
import com.ruraledu.service.GamificationService.RewardOutcome;
import java.lang.reflect.Field;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class GamificationServiceTest {

    @Mock
    private StudentRepository studentRepository;
    @Mock
    private QuizAttemptRepository quizAttemptRepository;
    @Mock
    private PointsTransactionRepository pointsTransactionRepository;
    @Mock
    private BadgeRepository badgeRepository;
    @Mock
    private StudentBadgeRepository studentBadgeRepository;

    private Clock fixedClock;
    private GamificationService gamificationService;

    @BeforeEach
    void setUp() {
        fixedClock = Clock.fixed(Instant.parse("2026-12-17T10:00:00Z"), ZoneOffset.UTC);
        gamificationService = new GamificationService(
                studentRepository,
                quizAttemptRepository,
                pointsTransactionRepository,
                badgeRepository,
                studentBadgeRepository,
                fixedClock
        );
    }

    @Test
    void awardQuizRewardsCalculatesPointsUpdatesConsecutiveStreakAndUnlocksBadges() throws Exception {
        Student student = new Student();
        setField(student, "id", 1L);
        student.setFullName("Asha Devi");
        student.setTotalPoints(10);
        student.setCurrentStreak(2);
        student.setLongestStreak(2);
        student.setLastActivityDate(LocalDate.of(2026, 12, 16));

        Lesson lesson = new Lesson();
        setField(lesson, "id", 10L);
        lesson.setTitle("Understanding Fractions");

        QuizAttempt attempt = new QuizAttempt();
        setField(attempt, "id", 50L);
        attempt.setStudent(student);
        attempt.setLesson(lesson);
        attempt.setScore(3);
        attempt.setTotalQuestions(3);

        Badge firstStep = buildBadge(1L, "FIRST_STEP", "First Step", "QUIZZES_COMPLETED", 1);
        Badge perfectScore = buildBadge(2L, "PERFECT_SCORE", "Perfect Score", "PERFECT_QUIZZES", 1);
        Badge risingStar = buildBadge(3L, "RISING_STAR", "Rising Star", "TOTAL_POINTS", 50);
        Badge streak3 = buildBadge(4L, "STREAK_3", "3-Day Streak", "STREAK_DAYS", 3);

        when(quizAttemptRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(studentRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(pointsTransactionRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(quizAttemptRepository.countByStudentId(1L)).thenReturn(1L);
        when(quizAttemptRepository.countPerfectAttemptsByStudentId(1L)).thenReturn(1L);
        when(studentBadgeRepository.findByStudentIdWithBadgeOrderByEarnedAtDesc(1L)).thenReturn(List.of());
        when(badgeRepository.findAll()).thenReturn(List.of(firstStep, perfectScore, risingStar, streak3));
        when(studentBadgeRepository.saveAll(anyList())).thenAnswer(inv -> inv.getArgument(0));

        RewardOutcome outcome = gamificationService.awardQuizRewards(student, attempt, lesson);

        // 3*10 + 5 completion + 10 perfect = 45 points; total = 10 + 45 = 55
        assertEquals(45, outcome.pointsEarned());
        assertEquals(55, outcome.totalPoints());
        assertEquals(3, outcome.currentStreak());
        assertEquals(3, outcome.longestStreak());
        assertEquals(4, outcome.newlyEarnedBadges().size());
        assertEquals(LocalDate.of(2026, 12, 17), student.getLastActivityDate());
    }

    @Test
    void awardQuizRewardsResetsStreakWhenDayMissedAndKeepsSameDayStreak() throws Exception {
        Student student = new Student();
        setField(student, "id", 2L);
        student.setTotalPoints(0);
        student.setCurrentStreak(5);
        student.setLongestStreak(5);
        student.setLastActivityDate(LocalDate.of(2026, 12, 14));

        Lesson lesson = new Lesson();
        setField(lesson, "id", 11L);
        lesson.setTitle("Decimals");

        QuizAttempt attempt = new QuizAttempt();
        setField(attempt, "id", 51L);
        attempt.setScore(1);
        attempt.setTotalQuestions(3);

        when(quizAttemptRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(studentRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(pointsTransactionRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(quizAttemptRepository.countByStudentId(2L)).thenReturn(4L);
        when(quizAttemptRepository.countPerfectAttemptsByStudentId(2L)).thenReturn(0L);
        when(studentBadgeRepository.findByStudentIdWithBadgeOrderByEarnedAtDesc(2L)).thenReturn(List.of());
        when(badgeRepository.findAll()).thenReturn(List.of());

        RewardOutcome firstToday = gamificationService.awardQuizRewards(student, attempt, lesson);
        assertEquals(15, firstToday.pointsEarned()); // 1*10 + 5
        assertEquals(1, firstToday.currentStreak());
        assertEquals(5, firstToday.longestStreak());

        // Second quiz same day keeps streak at 1
        QuizAttempt secondAttempt = new QuizAttempt();
        setField(secondAttempt, "id", 52L);
        secondAttempt.setScore(2);
        secondAttempt.setTotalQuestions(3);

        RewardOutcome secondToday = gamificationService.awardQuizRewards(student, secondAttempt, lesson);
        assertEquals(25, secondToday.pointsEarned());
        assertEquals(40, secondToday.totalPoints());
        assertEquals(1, secondToday.currentStreak());
    }

    @Test
    void getRewardsSummaryReturnsEarnedAndLockedBadgesAndPointsHistory() throws Exception {
        Student student = new Student();
        setField(student, "id", 1L);
        student.setTotalPoints(45);
        student.setCurrentStreak(1);
        student.setLongestStreak(2);
        student.setLastActivityDate(LocalDate.of(2026, 12, 17));

        Badge b1 = buildBadge(1L, "FIRST_STEP", "First Step", "QUIZZES_COMPLETED", 1);
        Badge b2 = buildBadge(2L, "RISING_STAR", "Rising Star", "TOTAL_POINTS", 50);

        StudentBadge earned = new StudentBadge();
        earned.setStudent(student);
        earned.setBadge(b1);
        setField(earned, "earnedAt", Instant.parse("2026-12-17T09:00:00Z"));

        PointsTransaction tx = new PointsTransaction();
        setField(tx, "id", 10L);
        tx.setPointsDelta(45);
        tx.setReason("Quiz: Fractions (3/3)");
        setField(tx, "createdAt", Instant.parse("2026-12-17T09:00:00Z"));

        when(studentRepository.findById(1L)).thenReturn(Optional.of(student));
        when(badgeRepository.findAll()).thenReturn(List.of(b2, b1));
        when(studentBadgeRepository.findByStudentIdWithBadgeOrderByEarnedAtDesc(1L)).thenReturn(List.of(earned));
        when(pointsTransactionRepository.findByStudentIdOrderByCreatedAtDesc(1L)).thenReturn(List.of(tx));

        RewardsSummaryDto summary = gamificationService.getRewardsSummary(1L);

        assertEquals(45, summary.totalPoints());
        assertEquals(1, summary.badgesEarnedCount());
        assertEquals(2, summary.totalBadgesCount());
        assertTrue(summary.badges().get(0).earned());
        assertFalse(summary.badges().get(1).earned());
        assertEquals(1, summary.pointsHistory().size());
    }

    private Badge buildBadge(Long id, String code, String name, String ruleType, int threshold) throws Exception {
        Badge badge = new Badge();
        setField(badge, "id", id);
        badge.setCode(code);
        badge.setName(name);
        badge.setDescription(name + " desc");
        badge.setRuleType(ruleType);
        badge.setThreshold(threshold);
        badge.setIcon("star");
        return badge;
    }

    private static void setField(Object target, String fieldName, Object value) throws Exception {
        Field field = target.getClass().getDeclaredField(fieldName);
        field.setAccessible(true);
        field.set(target, value);
    }
}
