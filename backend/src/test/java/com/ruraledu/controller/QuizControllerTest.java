package com.ruraledu.controller;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.ruraledu.config.SecurityConfig;
import com.ruraledu.dto.QuizDto;
import com.ruraledu.dto.QuizQuestionDto;
import com.ruraledu.dto.QuizResultDto;
import com.ruraledu.dto.QuizResultDto.QuestionFeedbackDto;
import com.ruraledu.entity.Student;
import com.ruraledu.security.JwtAuthenticationFilter;
import com.ruraledu.security.JwtService;
import com.ruraledu.service.QuizService;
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

@WebMvcTest(QuizController.class)
@Import({SecurityConfig.class, JwtService.class, JwtAuthenticationFilter.class})
@TestPropertySource(properties = {
        "app.jwt.secret=test-secret-key-at-least-32-bytes-long",
        "app.jwt.expiration-ms=3600000"
})
class QuizControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtService jwtService;

    @MockitoBean
    private QuizService quizService;

    @Test
    void quizEndpointsRequireJwt() throws Exception {
        mockMvc.perform(get("/api/lessons/10/quiz")).andExpect(status().isUnauthorized());
        mockMvc.perform(post("/api/lessons/10/quiz/submit")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"answers\":[]}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void getQuizHidesCorrectOptionAndSubmitScoresAnswers() throws Exception {
        String token = createToken(1L, "asha@rural.edu", 7);

        when(quizService.getQuizForLesson(10L)).thenReturn(new QuizDto(
                10L, "Operations on Fractions & Decimals", "Mathematics", 7, "Fractions & Decimals",
                List.of(new QuizQuestionDto(100L, "Fractions & Decimals", "What is 3/4?",
                        "0.25", "0.50", "0.75", "1.33", "EASY"))
        ));

        mockMvc.perform(get("/api/lessons/10/quiz").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.questions[0].questionText").value("What is 3/4?"))
                .andExpect(content().string(not(containsString("correctOption"))));

        when(quizService.submitQuiz(eq(1L), eq(10L), any())).thenReturn(new QuizResultDto(
                42L, 10L, "Operations on Fractions & Decimals", "Mathematics", "Fractions & Decimals",
                1, 1, 100, 25, 25, 1, 1, List.of(), Instant.parse("2026-12-17T12:00:00Z"),
                List.of(new QuestionFeedbackDto(100L, "What is 3/4?", "C", "C", true, "3/4 = 0.75"))
        ));

        mockMvc.perform(post("/api/lessons/10/quiz/submit")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"answers\":[{\"questionId\":100,\"selectedOption\":\"C\"}]}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.attemptId").value(42))
                .andExpect(jsonPath("$.score").value(1))
                .andExpect(jsonPath("$.pointsEarned").value(25))
                .andExpect(jsonPath("$.scorePercent").value(100));
    }

    @Test
    void submitQuizRejectsInvalidOptionLetter() throws Exception {
        String token = createToken(1L, "asha@rural.edu", 7);

        mockMvc.perform(post("/api/lessons/10/quiz/submit")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"answers\":[{\"questionId\":100,\"selectedOption\":\"E\"}]}"))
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
