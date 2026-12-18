package com.ruraledu.controller;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.ruraledu.config.SecurityConfig;
import com.ruraledu.dto.DashboardResponse;
import com.ruraledu.dto.StudentDto;
import com.ruraledu.entity.Student;
import com.ruraledu.security.JwtAuthenticationFilter;
import com.ruraledu.security.JwtService;
import com.ruraledu.service.DashboardService;
import java.lang.reflect.Field;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(DashboardController.class)
@Import({SecurityConfig.class, JwtService.class, JwtAuthenticationFilter.class})
@TestPropertySource(properties = {
        "app.jwt.secret=test-secret-key-at-least-32-bytes-long",
        "app.jwt.expiration-ms=3600000"
})
class DashboardControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtService jwtService;

    @MockitoBean
    private DashboardService dashboardService;

    @Test
    void dashboardRequiresAuthentication() throws Exception {
        mockMvc.perform(get("/api/dashboard"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void dashboardReturnsPersonalizedDataForAuthenticatedStudent() throws Exception {
        Student student = new Student();
        Field idField = Student.class.getDeclaredField("id");
        idField.setAccessible(true);
        idField.set(student, 4L);
        student.setEmail("kiran@rural.edu");
        student.setGrade(8);
        String token = jwtService.generateToken(student);

        DashboardResponse response = new DashboardResponse(
                new StudentDto(4L, "Kiran Patel", "kiran@rural.edu", 8, 120, 4, 5),
                6,
                2,
                33,
                3,
                85,
                1L,
                List.of(),
                List.of()
        );
        when(dashboardService.getDashboard(4L)).thenReturn(response);

        mockMvc.perform(get("/api/dashboard")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.student.fullName").value("Kiran Patel"))
                .andExpect(jsonPath("$.student.grade").value(8))
                .andExpect(jsonPath("$.student.totalPoints").value(120))
                .andExpect(jsonPath("$.completedLessonsCount").value(2))
                .andExpect(jsonPath("$.quizzesTaken").value(3))
                .andExpect(jsonPath("$.averageScorePercent").value(85));
    }
}
