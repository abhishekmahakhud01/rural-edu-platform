package com.ruraledu.util;

import java.util.Locale;

/**
 * Normalizes supported account roles for students and teachers.
 */
public final class UserRoles {

    public static final String STUDENT = "STUDENT";
    public static final String TEACHER = "TEACHER";

    private UserRoles() {
    }

    public static String normalize(String role) {
        if (role == null || role.isBlank()) {
            return STUDENT;
        }
        String normalized = role.trim().toUpperCase(Locale.ROOT);
        return TEACHER.equals(normalized) ? TEACHER : STUDENT;
    }
}
