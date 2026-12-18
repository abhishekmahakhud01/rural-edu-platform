package com.ruraledu.dto;

import com.ruraledu.entity.Subject;

public record SubjectDto(
        Long id,
        String name,
        String description,
        String icon
) {
    public static SubjectDto from(Subject subject) {
        return new SubjectDto(
                subject.getId(),
                subject.getName(),
                subject.getDescription(),
                subject.getIcon()
        );
    }
}
