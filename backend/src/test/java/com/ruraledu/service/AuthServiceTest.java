package com.ruraledu.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.ruraledu.dto.AuthResponse;
import com.ruraledu.dto.LoginRequest;
import com.ruraledu.dto.RegisterRequest;
import com.ruraledu.entity.Student;
import com.ruraledu.exception.ApiException;
import com.ruraledu.repository.StudentRepository;
import com.ruraledu.security.JwtService;
import java.lang.reflect.Field;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private StudentRepository studentRepository;

    private PasswordEncoder passwordEncoder;
    private JwtService jwtService;
    private AuthService authService;

    @BeforeEach
    void setUp() {
        passwordEncoder = new BCryptPasswordEncoder();
        jwtService = new JwtService("test-secret-key-at-least-32-bytes-long", 3600000L, new ObjectMapper());
        authService = new AuthService(studentRepository, passwordEncoder, jwtService);
    }

    @Test
    void registerHashesPasswordNormalizesEmailAndReturnsToken() throws Exception {
        when(studentRepository.existsByEmailIgnoreCase("asha@rural.edu")).thenReturn(false);
        when(studentRepository.save(any(Student.class))).thenAnswer(invocation -> {
            Student s = invocation.getArgument(0);
            Field idField = Student.class.getDeclaredField("id");
            idField.setAccessible(true);
            idField.set(s, 1L);
            return s;
        });

        AuthResponse response = authService.register(
                new RegisterRequest("  Asha Devi ", "  ASHA@rural.edu ", "secret123", 8));

        assertEquals(1L, response.student().id());
        assertEquals("Asha Devi", response.student().fullName());
        assertEquals("asha@rural.edu", response.student().email());
        assertEquals(8, response.student().grade());
        assertTrue(jwtService.parseToken(response.token()).isPresent());
    }

    @Test
    void registerRejectsDuplicateEmailWithConflict() {
        when(studentRepository.existsByEmailIgnoreCase("asha@rural.edu")).thenReturn(true);

        ApiException ex = assertThrows(ApiException.class, () ->
                authService.register(new RegisterRequest("Asha", "asha@rural.edu", "secret123", 7)));

        assertEquals(HttpStatus.CONFLICT, ex.getStatus());
    }

    @Test
    void loginSucceedsWithValidCredentialsAndFailsWithWrongPassword() throws Exception {
        Student student = new Student();
        Field idField = Student.class.getDeclaredField("id");
        idField.setAccessible(true);
        idField.set(student, 5L);
        student.setFullName("Ravi Kumar");
        student.setEmail("ravi@rural.edu");
        student.setGrade(9);
        student.setPasswordHash(passwordEncoder.encode("pass1234"));
        assertNotEquals("pass1234", student.getPasswordHash());

        when(studentRepository.findByEmailIgnoreCase("ravi@rural.edu")).thenReturn(Optional.of(student));

        AuthResponse ok = authService.login(new LoginRequest("ravi@rural.edu", "pass1234"));
        assertEquals(5L, ok.student().id());
        assertTrue(jwtService.parseToken(ok.token()).isPresent());

        ApiException bad = assertThrows(ApiException.class, () ->
                authService.login(new LoginRequest("ravi@rural.edu", "wrongpass")));
        assertEquals(HttpStatus.UNAUTHORIZED, bad.getStatus());
    }
}
