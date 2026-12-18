package com.ruraledu.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.ruraledu.config.SecurityConfig;
import com.ruraledu.dto.AuthResponse;
import com.ruraledu.dto.StudentDto;
import com.ruraledu.entity.Student;
import com.ruraledu.security.JwtAuthenticationFilter;
import com.ruraledu.security.JwtService;
import com.ruraledu.service.AuthService;
import java.lang.reflect.Field;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(AuthController.class)
@Import({SecurityConfig.class, JwtService.class, JwtAuthenticationFilter.class})
@TestPropertySource(properties = {
        "app.jwt.secret=test-secret-key-at-least-32-bytes-long",
        "app.jwt.expiration-ms=3600000"
})
class AuthControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtService jwtService;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private AuthService authService;

    @Test
    void registerCreatesAccountWithoutAuthToken() throws Exception {
        StudentDto dto = new StudentDto(1L, "Asha Devi", "asha@rural.edu", 7, 0, 0, 0);
        when(authService.register(any())).thenReturn(new AuthResponse("tok-123", dto));

        String payload = objectMapper.writeValueAsString(
                new java.util.LinkedHashMap<String, Object>() {{
                    put("fullName", "Asha Devi");
                    put("email", "asha@rural.edu");
                    put("password", "secret123");
                    put("grade", 7);
                }});

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.token").value("tok-123"))
                .andExpect(jsonPath("$.student.email").value("asha@rural.edu"));
    }

    @Test
    void registerRejectsInvalidGradeOutsideClasses5To10() throws Exception {
        String payload = """
                {"fullName":"Asha","email":"asha@rural.edu","password":"secret123","grade":4}
                """;

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.grade").exists());
    }

    @Test
    void meRequiresValidJwtToken() throws Exception {
        mockMvc.perform(get("/api/auth/me"))
                .andExpect(status().isUnauthorized());

        Student student = new Student();
        Field idField = Student.class.getDeclaredField("id");
        idField.setAccessible(true);
        idField.set(student, 9L);
        student.setEmail("meena@rural.edu");
        student.setGrade(6);
        String token = jwtService.generateToken(student);

        when(authService.getProfile(9L))
                .thenReturn(new StudentDto(9L, "Meena Kumari", "meena@rural.edu", 6, 30, 2, 2));

        mockMvc.perform(get("/api/auth/me")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.fullName").value("Meena Kumari"))
                .andExpect(jsonPath("$.grade").value(6));

        when(authService.updatePreferredLanguage(9L, "hi"))
                .thenReturn(new StudentDto(9L, "Meena Kumari", "meena@rural.edu", 6, 30, 2, 2, "hi"));

        mockMvc.perform(patch("/api/auth/language")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"preferredLanguage\":\"hi\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.preferredLanguage").value("hi"));

        when(authService.updatePreferredLanguage(9L, "or"))
                .thenReturn(new StudentDto(9L, "Meena Kumari", "meena@rural.edu", 6, 30, 2, 2, "or", "STUDENT"));

        mockMvc.perform(patch("/api/auth/language")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"preferredLanguage\":\"or\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.preferredLanguage").value("or"));
    }
}
