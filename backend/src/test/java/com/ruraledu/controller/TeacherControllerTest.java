package com.ruraledu.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.ruraledu.config.SecurityConfig;
import com.ruraledu.dto.TeacherDashboardDto;
import com.ruraledu.dto.TeacherLessonDto;
import com.ruraledu.dto.TeacherQuestionDto;
import com.ruraledu.entity.Student;
import com.ruraledu.security.JwtAuthenticationFilter;
import com.ruraledu.security.JwtService;
import com.ruraledu.service.TeacherService;
import com.ruraledu.util.UserRoles;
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

@WebMvcTest(TeacherController.class)
@Import({SecurityConfig.class, JwtService.class, JwtAuthenticationFilter.class})
@TestPropertySource(properties = {
        "app.jwt.secret=test-secret-key-at-least-32-bytes-long",
        "app.jwt.expiration-ms=3600000"
})
class TeacherControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtService jwtService;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private TeacherService teacherService;

    @Test
    void teacherEndpointsRejectUnauthenticatedAndStudentAccounts() throws Exception {
        mockMvc.perform(get("/api/teacher/dashboard")).andExpect(status().isUnauthorized());

        String studentToken = createToken(3L, "asha@rural.edu", 6, UserRoles.STUDENT);
        mockMvc.perform(get("/api/teacher/dashboard").header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message").value("Teacher access is required for this feature."));
    }

    @Test
    void teacherCanViewDashboardAndCreateLessonAndQuestion() throws Exception {
        String teacherToken = createToken(1L, "teacher@rural.edu", 6, UserRoles.TEACHER);

        when(teacherService.getDashboard(6)).thenReturn(new TeacherDashboardDto(
                6, 1L, 12L, 36L, 2L, 75, List.of(), List.of()));
        when(teacherService.createLesson(any())).thenReturn(new TeacherLessonDto(
                40L, 1L, "Mathematics", 6, "Custom Fractions", "Fractions", "Quick guide", 5, 1L));
        when(teacherService.addQuestionToLesson(eq(40L), any())).thenReturn(new TeacherQuestionDto(
                99L, 40L, "Custom Fractions", "Fractions", "What is 1/4 + 1/4?",
                "1/2", "1/4", "1", "2", "A", "Add numerators.", "EASY"));

        mockMvc.perform(get("/api/teacher/dashboard?grade=6")
                        .header("Authorization", "Bearer " + teacherToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalStudents").value(1))
                .andExpect(jsonPath("$.classAverageAccuracy").value(75));

        String lessonBody = objectMapper.writeValueAsString(new java.util.LinkedHashMap<String, Object>() {{
            put("subjectId", 1);
            put("grade", 6);
            put("title", "Custom Fractions");
            put("topic", "Fractions");
            put("summary", "Quick guide");
            put("content", "Fractions represent equal parts.");
        }});

        mockMvc.perform(post("/api/teacher/lessons")
                        .header("Authorization", "Bearer " + teacherToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(lessonBody))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(40));

        String questionBody = objectMapper.writeValueAsString(new java.util.LinkedHashMap<String, Object>() {{
            put("questionText", "What is 1/4 + 1/4?");
            put("optionA", "1/2");
            put("optionB", "1/4");
            put("optionC", "1");
            put("optionD", "2");
            put("correctOption", "A");
            put("difficulty", "EASY");
        }});

        mockMvc.perform(post("/api/teacher/lessons/40/questions")
                        .header("Authorization", "Bearer " + teacherToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(questionBody))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(99));
    }

    private String createToken(Long id, String email, int grade, String role) throws Exception {
        Student user = new Student();
        Field idField = Student.class.getDeclaredField("id");
        idField.setAccessible(true);
        idField.set(user, id);
        user.setEmail(email);
        user.setGrade(grade);
        user.setRole(role);
        return jwtService.generateToken(user);
    }
}
