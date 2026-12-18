package com.ruraledu.controller;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.ruraledu.config.SecurityConfig;
import com.ruraledu.dto.LessonDetailDto;
import com.ruraledu.dto.LessonSummaryDto;
import com.ruraledu.dto.SubjectDto;
import com.ruraledu.entity.Student;
import com.ruraledu.security.JwtAuthenticationFilter;
import com.ruraledu.security.JwtService;
import com.ruraledu.service.LessonService;
import java.lang.reflect.Field;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest({SubjectController.class, LessonController.class})
@Import({SecurityConfig.class, JwtService.class, JwtAuthenticationFilter.class})
@TestPropertySource(properties = {
        "app.jwt.secret=test-secret-key-at-least-32-bytes-long",
        "app.jwt.expiration-ms=3600000"
})
class LessonControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtService jwtService;

    @MockitoBean
    private LessonService lessonService;

    @Test
    void endpointsRequireJwtAuthentication() throws Exception {
        mockMvc.perform(get("/api/subjects")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/lessons")).andExpect(status().isUnauthorized());
    }

    @Test
    void authenticatedStudentCanBrowseSubjectsLessonsAndDetail() throws Exception {
        String token = createToken(3L, "asha@rural.edu", 7);

        when(lessonService.listSubjects()).thenReturn(List.of(
                new SubjectDto(1L, "Mathematics", "Math skills", "calculator"),
                new SubjectDto(2L, "Science", "Science skills", "flask")
        ));
        when(lessonService.listLessons(3L, 7, 1L)).thenReturn(List.of(
                new LessonSummaryDto(10L, 1L, "Mathematics", 7, "Operations on Fractions & Decimals",
                        "Fractions & Decimals", "Convert fractions", 1, false)
        ));
        when(lessonService.getLessonDetail(3L, 10L)).thenReturn(
                new LessonDetailDto(10L, 1L, "Mathematics", 7, "Operations on Fractions & Decimals",
                        "Fractions & Decimals", "Convert fractions", "Full lesson text", 1, false)
        );

        mockMvc.perform(get("/api/subjects").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].name").value("Mathematics"));

        mockMvc.perform(get("/api/lessons?grade=7&subjectId=1").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].title").value("Operations on Fractions & Decimals"));

        mockMvc.perform(get("/api/lessons/10").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").value("Full lesson text"));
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
