package com.ruraledu.dto;

import com.ruraledu.entity.Badge;

public record BadgeDto(
        Long id,
        String code,
        String name,
        String description,
        String ruleType,
        int threshold,
        String icon
) {
    public static BadgeDto from(Badge badge) {
        return new BadgeDto(
                badge.getId(),
                badge.getCode(),
                badge.getName(),
                badge.getDescription(),
                badge.getRuleType(),
                badge.getThreshold(),
                badge.getIcon()
        );
    }
}
