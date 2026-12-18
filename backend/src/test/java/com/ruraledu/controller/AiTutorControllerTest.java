package com.ruraledu.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.ruraledu.config.SecurityConfig;
import com.ruraledu.dto.TutorResponse;
import com.ruraledu.dto.TutorResponse.RecommendedLessonDto;
import com.ruraledu.entity.Student;
import com.ruraledu.security.JwtAuthenticationFilter;
import com.ruraledu.security.JwtService;
import com.ruraledu.service.AiTutorService;
import java.lang.reflect.Field;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(AiTutorController.class)
@Import({SecurityConfig.class, JwtService.class, JwtAuthenticationFilter.class})
@TestPropertySource(properties = {
        "app.jwt.secret=test-secret-key-at-least-32-bytes-long",
        "app.jwt.expiration-ms=3600000"
})
class AiTutorControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtService jwtService;

    @MockitoBean
    private AiTutorService aiTutorService;

    @Test
    void aiTutorRequiresJwt() throws Exception {
        mockMvc.perform(post("/api/ai/tutor")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"topic\":\"Fractions\"}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void authenticatedStudentReceivesPersonalizedTutorResponse() throws Exception {
        Student student = new Student();
        Field idField = Student.class.getDeclaredField("id");
        idField.setAccessible(true);
        idField.set(student, 5L);
        student.setEmail("asha@rural.edu");
        student.setGrade(7);
        String token = jwtService.generateToken(student);

        when(aiTutorService.askTutor(eq(5L), any())).thenReturn(new TutorResponse(
                "Fractions & Decimals",
                "Mathematics",
                "GEMINI",
                "Find a common denominator before adding fractions.",
                List.of("Convert 1/3 to 2/6", "Add 2/6 + 1/6 = 3/6 = 1/2"),
                List.of("Do not add denominators directly."),
                List.of(new RecommendedLessonDto(
                        10L, "Operations on Fractions & Decimals", "Mathematics",
                        "Fractions & Decimals", 7, "Weak topic (33% accuracy)"))
        ));

        mockMvc.perform(post("/api/ai/tutor")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"topic\":\"Fractions & Decimals\",\"question\":\"How to add 1/3 and 1/6?\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.focusTopic").value("Fractions & Decimals"))
                .andExpect(jsonPath("$.poweredBy").value("GEMINI"))
                .andExpect(jsonPath("$.keySteps[0]").value("Convert 1/3 to 2/6"))
                .andExpect(jsonPath("$.recommendedLessons[0].lessonId").value(10));
    }
}
