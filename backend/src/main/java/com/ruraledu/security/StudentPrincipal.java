package com.ruraledu.security;

import com.ruraledu.util.UserRoles;

public record StudentPrincipal(Long studentId, String email, Integer grade, String role) {

    public StudentPrincipal(Long studentId, String email, Integer grade) {
        this(studentId, email, grade, UserRoles.STUDENT);
    }

    public boolean isTeacher() {
        return UserRoles.TEACHER.equals(UserRoles.normalize(role));
    }
}
