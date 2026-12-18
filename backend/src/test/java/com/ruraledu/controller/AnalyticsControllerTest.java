package com.ruraledu.controller;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.ruraledu.config.SecurityConfig;
import com.ruraledu.dto.TopicAnalysisDto;
import com.ruraledu.dto.TopicAnalysisDto.MistakeSummaryDto;
import com.ruraledu.dto.TopicAnalysisDto.TopicPerformanceDto;
import com.ruraledu.entity.Student;
import com.ruraledu.security.JwtAuthenticationFilter;
import com.ruraledu.security.JwtService;
import com.ruraledu.service.TopicAnalysisService;
import java.lang.reflect.Field;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(AnalyticsController.class)
@Import({SecurityConfig.class, JwtService.class, JwtAuthenticationFilter.class})
@TestPropertySource(properties = {
        "app.jwt.secret=test-secret-key-at-least-32-bytes-long",
        "app.jwt.expiration-ms=3600000"
})
class AnalyticsControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtService jwtService;

    @MockitoBean
    private TopicAnalysisService topicAnalysisService;

    @Test
    void topicAnalyticsRequiresJwt() throws Exception {
        mockMvc.perform(get("/api/analytics/topics")).andExpect(status().isUnauthorized());
    }

    @Test
    void authenticatedStudentReceivesWeakAndStrongTopicBreakdown() throws Exception {
        Student student = new Student();
        Field idField = Student.class.getDeclaredField("id");
        idField.setAccessible(true);
        idField.set(student, 3L);
        student.setEmail("asha@rural.edu");
        student.setGrade(7);
        String token = jwtService.generateToken(student);

        TopicPerformanceDto weak = new TopicPerformanceDto(
                "Fractions", "Mathematics", 10L, "Operations on Fractions & Decimals", 3, 1, 2, 33, "WEAK");
        TopicPerformanceDto strong = new TopicPerformanceDto(
                "Plant Biology", "Science", 12L, "Nutrition in Plants & Photosynthesis", 3, 3, 0, 100, "STRONG");
        MistakeSummaryDto mistake = new MistakeSummaryDto(
                14L, "Mathematics", "Fractions", 10L, "Operations on Fractions & Decimals",
                "What is 1/3 + 1/6?", "A", "B", "2/6 + 1/6 = 1/2");

        when(topicAnalysisService.analyzeStudentTopics(3L)).thenReturn(new TopicAnalysisDto(
                6, 67, 1, 0, 1,
                List.of(weak, strong), List.of(weak), List.of(strong), List.of(mistake)
        ));

        mockMvc.perform(get("/api/analytics/topics").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.overallAccuracyPercent").value(67))
                .andExpect(jsonPath("$.weakTopics[0].topic").value("Fractions"))
                .andExpect(jsonPath("$.weakTopics[0].status").value("WEAK"))
                .andExpect(jsonPath("$.strongTopics[0].topic").value("Plant Biology"))
                .andExpect(jsonPath("$.recentMistakes[0].questionId").value(14));
    }
}
