package com.ruraledu.controller;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.ruraledu.config.SecurityConfig;
import com.ruraledu.dto.LearningHistoryDto;
import com.ruraledu.dto.LearningHistoryDto.AttemptHistoryItemDto;
import com.ruraledu.dto.QuizResultDto;
import com.ruraledu.dto.QuizResultDto.QuestionFeedbackDto;
import com.ruraledu.entity.Student;
import com.ruraledu.security.JwtAuthenticationFilter;
import com.ruraledu.security.JwtService;
import com.ruraledu.service.ProgressService;
import java.lang.reflect.Field;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(ProgressController.class)
@Import({SecurityConfig.class, JwtService.class, JwtAuthenticationFilter.class})
@TestPropertySource(properties = {
        "app.jwt.secret=test-secret-key-at-least-32-bytes-long",
        "app.jwt.expiration-ms=3600000"
})
class ProgressControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtService jwtService;

    @MockitoBean
    private ProgressService progressService;

    @Test
    void progressEndpointsRequireJwt() throws Exception {
        mockMvc.perform(get("/api/progress")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/progress/attempts/10")).andExpect(status().isUnauthorized());
    }

    @Test
    void authenticatedStudentCanFetchLearningHistoryAndAttemptDetails() throws Exception {
        String token = createToken(7L, "asha@rural.edu", 7);

        when(progressService.getLearningHistory(7L)).thenReturn(new LearningHistoryDto(
                1, 1, 67,
                List.of(new AttemptHistoryItemDto(
                        50L, 10L, "Operations on Fractions & Decimals", "Mathematics", 7,
                        "Fractions & Decimals", 2, 3, 67, 0, Instant.parse("2026-12-17T12:00:00Z")
                ))
        ));

        when(progressService.getAttemptDetails(7L, 50L)).thenReturn(new QuizResultDto(
                50L, 10L, "Operations on Fractions & Decimals", "Mathematics", "Fractions & Decimals",
                2, 3, 67, 25, 25, 1, 1, List.of(), Instant.parse("2026-12-17T12:00:00Z"),
                List.of(new QuestionFeedbackDto(100L, "Q1?", "B", "B", true, "Correct"))
        ));

        mockMvc.perform(get("/api/progress").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalAttempts").value(1))
                .andExpect(jsonPath("$.completedLessonsCount").value(1))
                .andExpect(jsonPath("$.attempts[0].attemptId").value(50));

        mockMvc.perform(get("/api/progress/attempts/50").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.attemptId").value(50))
                .andExpect(jsonPath("$.results[0].selectedOption").value("B"));
    }

    private String createToken(Long id, String email, int grade) throws Exception {
        Student student = new Student();
        Field idField = Student.class.getDeclaredField("id");
        idField.setAccessible(true);
        idField.set(student, id);
        student.setEmail(email);
        student.setGrade(grade);
        return jwtService.generateToken(student);
    }
}
