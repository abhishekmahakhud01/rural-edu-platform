package com.ruraledu.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record RegisterRequest(
        @NotBlank(message = "Full name is required")
        @Size(max = 120, message = "Full name must be at most 120 characters")
        String fullName,

        @NotBlank(message = "Email is required")
        @Email(message = "Enter a valid email address")
        @Size(max = 160, message = "Email must be at most 160 characters")
        String email,

        @NotBlank(message = "Password is required")
        @Size(min = 6, max = 100, message = "Password must be at least 6 characters")
        String password,

        @NotNull(message = "Class (grade) is required")
        @Min(value = 5, message = "Class must be between 5 and 10")
        @Max(value = 10, message = "Class must be between 5 and 10")
        Integer grade,

        @Pattern(regexp = "^(?i)(en|hi|mr|ta|te|bn|or)$", message = "Unsupported language code")
        String preferredLanguage,

        @Pattern(regexp = "^(?i)(STUDENT|TEACHER)$", message = "Role must be STUDENT or TEACHER")
        String role
) {
    public RegisterRequest(String fullName, String email, String password, Integer grade) {
        this(fullName, email, password, grade, "en", "STUDENT");
    }

    public RegisterRequest(
            String fullName,
            String email,
            String password,
            Integer grade,
            String preferredLanguage) {
        this(fullName, email, password, grade, preferredLanguage, "STUDENT");
    }
}
