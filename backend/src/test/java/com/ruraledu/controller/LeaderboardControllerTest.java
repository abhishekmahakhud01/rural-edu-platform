package com.ruraledu.controller;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.ruraledu.config.SecurityConfig;
import com.ruraledu.dto.LeaderboardDto;
import com.ruraledu.dto.LeaderboardDto.LeaderboardEntryDto;
import com.ruraledu.entity.Student;
import com.ruraledu.security.JwtAuthenticationFilter;
import com.ruraledu.security.JwtService;
import com.ruraledu.service.LeaderboardService;
import java.lang.reflect.Field;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(LeaderboardController.class)
@Import({SecurityConfig.class, JwtService.class, JwtAuthenticationFilter.class})
@TestPropertySource(properties = {
        "app.jwt.secret=test-secret-key-at-least-32-bytes-long",
        "app.jwt.expiration-ms=3600000"
})
class LeaderboardControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtService jwtService;

    @MockitoBean
    private LeaderboardService leaderboardService;

    @Test
    void leaderboardRequiresJwt() throws Exception {
        mockMvc.perform(get("/api/leaderboard")).andExpect(status().isUnauthorized());
    }

    @Test
    void authenticatedStudentGetsRankingsWithoutPrivateEmails() throws Exception {
        Student student = new Student();
        Field idField = Student.class.getDeclaredField("id");
        idField.setAccessible(true);
        idField.set(student, 2L);
        student.setEmail("asha@rural.edu");
        student.setGrade(7);
        String token = jwtService.generateToken(student);

        LeaderboardEntryDto e1 = new LeaderboardEntryDto(1, 1L, "Ravi Kumar", 8, 120, 4, 3L, false);
        LeaderboardEntryDto e2 = new LeaderboardEntryDto(2, 2L, "Asha Devi", 7, 90, 2, 2L, true);
        when(leaderboardService.getLeaderboard(2L, null))
                .thenReturn(new LeaderboardDto(null, 2L, e2, List.of(e1, e2)));

        mockMvc.perform(get("/api/leaderboard").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalStudents").value(2))
                .andExpect(jsonPath("$.currentStudent.rank").value(2))
                .andExpect(jsonPath("$.entries[0].fullName").value("Ravi Kumar"))
                .andExpect(jsonPath("$.entries[1].currentUser").value(true))
                .andExpect(content().string(not(containsString("email"))));
    }
}
