package com.ruraledu.dto;

import java.util.List;

public record LeaderboardDto(
        Integer gradeFilter,
        long totalStudents,
        LeaderboardEntryDto currentStudent,
        List<LeaderboardEntryDto> entries
) {
    public record LeaderboardEntryDto(
            int rank,
            Long studentId,
            String fullName,
            int grade,
            int totalPoints,
            int currentStreak,
            long badgesCount,
            boolean currentUser
    ) {
    }
}
