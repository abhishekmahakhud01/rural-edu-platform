package com.ruraledu.dto;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

public record RewardsSummaryDto(
        int totalPoints,
        int currentStreak,
        int longestStreak,
        LocalDate lastActivityDate,
        int badgesEarnedCount,
        int totalBadgesCount,
        List<BadgeProgressDto> badges,
        List<PointsHistoryItemDto> pointsHistory
) {
    public record BadgeProgressDto(
            Long id,
            String code,
            String name,
            String description,
            String ruleType,
            int threshold,
            String icon,
            boolean earned,
            Instant earnedAt
    ) {
    }

    public record PointsHistoryItemDto(
            Long id,
            int pointsDelta,
            String reason,
            Instant createdAt
    ) {
    }
}
