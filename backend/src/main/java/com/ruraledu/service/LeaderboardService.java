package com.ruraledu.service;

import com.ruraledu.dto.LeaderboardDto;
import com.ruraledu.dto.LeaderboardDto.LeaderboardEntryDto;
import com.ruraledu.entity.Student;
import com.ruraledu.exception.ApiException;
import com.ruraledu.repository.StudentBadgeRepository;
import com.ruraledu.repository.StudentRepository;
import com.ruraledu.util.UserRoles;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Computes tie-aware student rankings by total earned points, optionally scoped by class (5-10).
 */
@Service
public class LeaderboardService {

    private final StudentRepository studentRepository;
    private final StudentBadgeRepository studentBadgeRepository;

    public LeaderboardService(
            StudentRepository studentRepository,
            StudentBadgeRepository studentBadgeRepository) {
        this.studentRepository = studentRepository;
        this.studentBadgeRepository = studentBadgeRepository;
    }

    @Transactional(readOnly = true)
    public LeaderboardDto getLeaderboard(Long currentStudentId, Integer grade) {
        if (grade != null && (grade < 5 || grade > 10)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Class (grade) must be between 5 and 10.");
        }

        Student currentStudent = studentRepository.findById(currentStudentId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Student account not found."));

        List<Student> topStudents = grade != null
                ? studentRepository.findTop50ByRoleAndGradeOrderByTotalPointsDescCreatedAtAsc(UserRoles.STUDENT, grade)
                : studentRepository.findTop50ByRoleOrderByTotalPointsDescCreatedAtAsc(UserRoles.STUDENT);

        long totalStudents = grade != null
                ? studentRepository.countByRoleAndGrade(UserRoles.STUDENT, grade)
                : studentRepository.countByRole(UserRoles.STUDENT);

        Map<Long, Long> badgeCounts = loadBadgeCounts(topStudents, currentStudent);

        List<LeaderboardEntryDto> entries = new ArrayList<>(topStudents.size());
        LeaderboardEntryDto currentEntry = null;
        int currentRank = 0;
        Integer previousPoints = null;

        for (int i = 0; i < topStudents.size(); i++) {
            Student s = topStudents.get(i);
            if (previousPoints == null || !previousPoints.equals(s.getTotalPoints())) {
                currentRank = i + 1;
                previousPoints = s.getTotalPoints();
            }
            boolean isCurrent = s.getId().equals(currentStudentId);
            LeaderboardEntryDto entry = new LeaderboardEntryDto(
                    currentRank,
                    s.getId(),
                    s.getFullName(),
                    s.getGrade(),
                    s.getTotalPoints(),
                    s.getCurrentStreak(),
                    badgeCounts.getOrDefault(s.getId(), 0L),
                    isCurrent
            );
            entries.add(entry);
            if (isCurrent) {
                currentEntry = entry;
            }
        }

        boolean isCurrentUserStudent = !UserRoles.TEACHER.equals(UserRoles.normalize(currentStudent.getRole()));
        if (currentEntry == null && isCurrentUserStudent
                && (grade == null || grade.equals(currentStudent.getGrade()))) {
            long higherCount = grade != null
                    ? studentRepository.countByRoleAndGradeAndTotalPointsGreaterThan(
                            UserRoles.STUDENT, grade, currentStudent.getTotalPoints())
                    : studentRepository.countByRoleAndTotalPointsGreaterThan(
                            UserRoles.STUDENT, currentStudent.getTotalPoints());
            currentEntry = new LeaderboardEntryDto(
                    (int) higherCount + 1,
                    currentStudent.getId(),
                    currentStudent.getFullName(),
                    currentStudent.getGrade(),
                    currentStudent.getTotalPoints(),
                    currentStudent.getCurrentStreak(),
                    badgeCounts.getOrDefault(currentStudent.getId(), 0L),
                    true
            );
        }

        return new LeaderboardDto(grade, totalStudents, currentEntry, entries);
    }

    private Map<Long, Long> loadBadgeCounts(List<Student> topStudents, Student currentStudent) {
        List<Long> ids = new ArrayList<>(topStudents.size() + 1);
        for (Student s : topStudents) {
            ids.add(s.getId());
        }
        if (!ids.contains(currentStudent.getId())) {
            ids.add(currentStudent.getId());
        }

        Map<Long, Long> counts = new HashMap<>();
        if (ids.isEmpty()) {
            return counts;
        }
        for (Object[] row : studentBadgeRepository.countBadgesByStudentIds(ids)) {
            Long studentId = (Long) row[0];
            Long count = (Long) row[1];
            counts.put(studentId, count);
        }
        return counts;
    }
}
