package com.ruraledu.controller;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.ruraledu.config.SecurityConfig;
import com.ruraledu.dto.AiPracticeQuizDto;
import com.ruraledu.dto.AiPracticeResultDto;
import com.ruraledu.dto.QuizQuestionDto;
import com.ruraledu.dto.QuizResultDto.QuestionFeedbackDto;
import com.ruraledu.entity.Student;
import com.ruraledu.security.JwtAuthenticationFilter;
import com.ruraledu.security.JwtService;
import com.ruraledu.service.AiPracticeService;
import java.lang.reflect.Field;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(AiPracticeController.class)
@Import({SecurityConfig.class, JwtService.class, JwtAuthenticationFilter.class})
@TestPropertySource(properties = {
        "app.jwt.secret=test-secret-key-at-least-32-bytes-long",
        "app.jwt.expiration-ms=3600000"
})
class AiPracticeControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtService jwtService;

    @MockitoBean
    private AiPracticeService aiPracticeService;

    @Test
    void practiceEndpointsRequireJwt() throws Exception {
        mockMvc.perform(post("/api/ai/practice/generate")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(post("/api/ai/practice/1/submit")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"answers\":[]}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void generateHidesCorrectOptionAndSubmitReturnsValidatedScore() throws Exception {
        String token = createToken(5L, "asha@rural.edu", 7);

        when(aiPracticeService.generatePractice(eq(5L), any())).thenReturn(new AiPracticeQuizDto(
                88L, "Mathematics", "Fractions & Decimals", 7, "GEMINI",
                List.of(new QuizQuestionDto(1000L, "Fractions & Decimals", "What is 1/2 + 1/4?",
                        "1/6", "3/4", "2/6", "1", "PRACTICE"))
        ));

        mockMvc.perform(post("/api/ai/practice/generate")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"topic\":\"Fractions & Decimals\",\"questionCount\":1}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.sessionId").value(88))
                .andExpect(jsonPath("$.poweredBy").value("GEMINI"))
                .andExpect(content().string(not(containsString("correctOption"))));

        when(aiPracticeService.submitPractice(eq(5L), eq(88L), any())).thenReturn(new AiPracticeResultDto(
                88L, "Mathematics", "Fractions & Decimals", 1, 1, 100, 5, 50,
                Instant.parse("2026-12-17T15:00:00Z"),
                List.of(new QuestionFeedbackDto(1000L, "What is 1/2 + 1/4?", "B", "B", true, "2/4 + 1/4 = 3/4"))
        ));

        mockMvc.perform(post("/api/ai/practice/88/submit")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"answers\":[{\"questionId\":1000,\"selectedOption\":\"B\"}]}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.score").value(1))
                .andExpect(jsonPath("$.pointsEarned").value(5));
    }

    @Test
    void generateRejectsQuestionCountAboveTwentyOrInvalidDifficulty() throws Exception {
        String token = createToken(5L, "asha@rural.edu", 7);

        mockMvc.perform(post("/api/ai/practice/generate")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"topic\":\"Fractions\",\"questionCount\":21,\"difficulty\":\"IMPOSSIBLE\"}"))
                .andExpect(status().isBadRequest());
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
