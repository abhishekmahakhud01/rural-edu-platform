package com.ruraledu.controller;

import com.ruraledu.dto.AuthResponse;
import com.ruraledu.dto.LoginRequest;
import com.ruraledu.dto.RegisterRequest;
import com.ruraledu.dto.StudentDto;
import com.ruraledu.dto.UpdateLanguageRequest;
import com.ruraledu.security.StudentPrincipal;
import com.ruraledu.service.AuthService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/register")
    public ResponseEntity<AuthResponse> register(@Valid @RequestBody RegisterRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(authService.register(request));
    }

    @PostMapping("/login")
    public ResponseEntity<AuthResponse> login(@Valid @RequestBody LoginRequest request) {
        return ResponseEntity.ok(authService.login(request));
    }

    @GetMapping("/me")
    public ResponseEntity<StudentDto> me(@AuthenticationPrincipal StudentPrincipal principal) {
        return ResponseEntity.ok(authService.getProfile(principal.studentId()));
    }

    @PatchMapping("/language")
    public ResponseEntity<StudentDto> updateLanguage(
            @AuthenticationPrincipal StudentPrincipal principal,
            @Valid @RequestBody UpdateLanguageRequest request) {
        return ResponseEntity.ok(
                authService.updatePreferredLanguage(principal.studentId(), request.preferredLanguage()));
    }
}
