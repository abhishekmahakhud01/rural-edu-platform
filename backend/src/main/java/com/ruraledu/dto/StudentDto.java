package com.ruraledu.dto;

import com.ruraledu.entity.Student;
import com.ruraledu.util.UserRoles;

public record StudentDto(
        Long id,
        String fullName,
        String email,
        Integer grade,
        Integer totalPoints,
        Integer currentStreak,
        Integer longestStreak,
        String preferredLanguage,
        String role
) {
    public StudentDto(
            Long id,
            String fullName,
            String email,
            Integer grade,
            Integer totalPoints,
            Integer currentStreak,
            Integer longestStreak) {
        this(id, fullName, email, grade, totalPoints, currentStreak, longestStreak, "en", UserRoles.STUDENT);
    }

    public StudentDto(
            Long id,
            String fullName,
            String email,
            Integer grade,
            Integer totalPoints,
            Integer currentStreak,
            Integer longestStreak,
            String preferredLanguage) {
        this(id, fullName, email, grade, totalPoints, currentStreak, longestStreak, preferredLanguage, UserRoles.STUDENT);
    }

    public static StudentDto from(Student student) {
        return new StudentDto(
                student.getId(),
                student.getFullName(),
                student.getEmail(),
                student.getGrade(),
                student.getTotalPoints(),
                student.getCurrentStreak(),
                student.getLongestStreak(),
                student.getPreferredLanguage() != null ? student.getPreferredLanguage() : "en",
                UserRoles.normalize(student.getRole())
        );
    }
}
