package com.ruraledu.service;

import com.ruraledu.dto.AuthResponse;
import com.ruraledu.dto.LoginRequest;
import com.ruraledu.dto.RegisterRequest;
import com.ruraledu.dto.StudentDto;
import com.ruraledu.entity.Student;
import com.ruraledu.exception.ApiException;
import com.ruraledu.repository.StudentRepository;
import com.ruraledu.security.JwtService;
import com.ruraledu.util.SupportedLanguages;
import com.ruraledu.util.UserRoles;
import java.util.Locale;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {

    private final StudentRepository studentRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    public AuthService(
            StudentRepository studentRepository,
            PasswordEncoder passwordEncoder,
            JwtService jwtService) {
        this.studentRepository = studentRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
    }

    @Transactional
    public AuthResponse register(RegisterRequest request) {
        String normalizedEmail = request.email().trim().toLowerCase(Locale.ROOT);
        if (studentRepository.existsByEmailIgnoreCase(normalizedEmail)) {
            throw new ApiException(HttpStatus.CONFLICT, "An account with this email already exists.");
        }

        Student student = new Student();
        student.setFullName(request.fullName().trim());
        student.setEmail(normalizedEmail);
        student.setPasswordHash(passwordEncoder.encode(request.password()));
        student.setGrade(request.grade());
        student.setPreferredLanguage(SupportedLanguages.normalize(request.preferredLanguage()));
        student.setRole(UserRoles.normalize(request.role()));

        Student saved = studentRepository.save(student);
        String token = jwtService.generateToken(saved);
        return new AuthResponse(token, StudentDto.from(saved));
    }

    @Transactional(readOnly = true)
    public AuthResponse login(LoginRequest request) {
        String normalizedEmail = request.email().trim().toLowerCase(Locale.ROOT);
        Student student = studentRepository.findByEmailIgnoreCase(normalizedEmail)
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Invalid email or password."));

        if (!passwordEncoder.matches(request.password(), student.getPasswordHash())) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Invalid email or password.");
        }

        String token = jwtService.generateToken(student);
        return new AuthResponse(token, StudentDto.from(student));
    }

    @Transactional(readOnly = true)
    public StudentDto getProfile(Long studentId) {
        Student student = studentRepository.findById(studentId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Student account not found."));
        return StudentDto.from(student);
    }

    @Transactional
    public StudentDto updatePreferredLanguage(Long studentId, String languageCode) {
        Student student = studentRepository.findById(studentId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Student account not found."));
        student.setPreferredLanguage(SupportedLanguages.normalize(languageCode));
        Student saved = studentRepository.save(student);
        return StudentDto.from(saved);
    }
}
