package com.ruraledu.controller;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.ruraledu.config.SecurityConfig;
import com.ruraledu.dto.RewardsSummaryDto;
import com.ruraledu.dto.RewardsSummaryDto.BadgeProgressDto;
import com.ruraledu.dto.RewardsSummaryDto.PointsHistoryItemDto;
import com.ruraledu.entity.Student;
import com.ruraledu.security.JwtAuthenticationFilter;
import com.ruraledu.security.JwtService;
import com.ruraledu.service.GamificationService;
import java.lang.reflect.Field;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(RewardController.class)
@Import({SecurityConfig.class, JwtService.class, JwtAuthenticationFilter.class})
@TestPropertySource(properties = {
        "app.jwt.secret=test-secret-key-at-least-32-bytes-long",
        "app.jwt.expiration-ms=3600000"
})
class RewardControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtService jwtService;

    @MockitoBean
    private GamificationService gamificationService;

    @Test
    void rewardsEndpointRequiresAuthentication() throws Exception {
        mockMvc.perform(get("/api/rewards")).andExpect(status().isUnauthorized());
    }

    @Test
    void authenticatedStudentGetsPointsBadgesAndStreakSummary() throws Exception {
        Student student = new Student();
        Field idField = Student.class.getDeclaredField("id");
        idField.setAccessible(true);
        idField.set(student, 4L);
        student.setEmail("asha@rural.edu");
        student.setGrade(7);
        String token = jwtService.generateToken(student);

        when(gamificationService.getRewardsSummary(4L)).thenReturn(new RewardsSummaryDto(
                45, 2, 3, LocalDate.of(2026, 12, 17), 1, 8,
                List.of(new BadgeProgressDto(1L, "FIRST_STEP", "First Step", "Complete first quiz",
                        "QUIZZES_COMPLETED", 1, "sparkles", true, Instant.parse("2026-12-17T10:00:00Z"))),
                List.of(new PointsHistoryItemDto(10L, 45, "Quiz: Fractions (3/3)",
                        Instant.parse("2026-12-17T10:00:00Z")))
        ));

        mockMvc.perform(get("/api/rewards").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalPoints").value(45))
                .andExpect(jsonPath("$.currentStreak").value(2))
                .andExpect(jsonPath("$.badgesEarnedCount").value(1))
                .andExpect(jsonPath("$.badges[0].code").value("FIRST_STEP"))
                .andExpect(jsonPath("$.pointsHistory[0].pointsDelta").value(45));
    }
}
