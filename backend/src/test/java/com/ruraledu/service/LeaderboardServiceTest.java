package com.ruraledu.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.Mockito.when;

import com.ruraledu.dto.LeaderboardDto;
import com.ruraledu.entity.Student;
import com.ruraledu.exception.ApiException;
import com.ruraledu.repository.StudentBadgeRepository;
import com.ruraledu.repository.StudentRepository;
import com.ruraledu.util.UserRoles;
import java.lang.reflect.Field;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;

@ExtendWith(MockitoExtension.class)
class LeaderboardServiceTest {

    @Mock
    private StudentRepository studentRepository;
    @Mock
    private StudentBadgeRepository studentBadgeRepository;

    private LeaderboardService leaderboardService;

    @BeforeEach
    void setUp() {
        leaderboardService = new LeaderboardService(studentRepository, studentBadgeRepository);
    }

    @Test
    void getLeaderboardOrdersByPointsHandlesTiesAndHighlightsCurrentUser() throws Exception {
        Student s1 = buildStudent(1L, "Ravi Kumar", 8, 120, 4);
        Student s2 = buildStudent(2L, "Asha Devi", 7, 90, 2);
        Student s3 = buildStudent(3L, "Meena Kumari", 7, 90, 3);
        Student s4 = buildStudent(4L, "Sohan Lal", 6, 45, 1);

        when(studentRepository.findById(2L)).thenReturn(Optional.of(s2));
        when(studentRepository.findTop50ByRoleOrderByTotalPointsDescCreatedAtAsc(UserRoles.STUDENT))
                .thenReturn(List.of(s1, s2, s3, s4));
        when(studentRepository.countByRole(UserRoles.STUDENT)).thenReturn(4L);
        when(studentBadgeRepository.countBadgesByStudentIds(anyCollection()))
                .thenReturn(List.of(new Object[]{1L, 3L}, new Object[]{2L, 2L}));

        LeaderboardDto dto = leaderboardService.getLeaderboard(2L, null);

        assertNull(dto.gradeFilter());
        assertEquals(4L, dto.totalStudents());
        assertEquals(4, dto.entries().size());

        // Standard competition ranking: 1, 2, 2, 4
        assertEquals(1, dto.entries().get(0).rank());
        assertEquals("Ravi Kumar", dto.entries().get(0).fullName());
        assertEquals(3L, dto.entries().get(0).badgesCount());
        assertFalse(dto.entries().get(0).currentUser());

        assertEquals(2, dto.entries().get(1).rank());
        assertTrue(dto.entries().get(1).currentUser());
        assertEquals(2, dto.entries().get(2).rank());
        assertEquals(4, dto.entries().get(3).rank());

        assertEquals(2, dto.currentStudent().rank());
        assertEquals(90, dto.currentStudent().totalPoints());
    }

    @Test
    void getLeaderboardFiltersByGradeAndRejectsInvalidGrade() throws Exception {
        Student s2 = buildStudent(2L, "Asha Devi", 7, 90, 2);
        when(studentRepository.findById(2L)).thenReturn(Optional.of(s2));
        when(studentRepository.findTop50ByRoleAndGradeOrderByTotalPointsDescCreatedAtAsc(UserRoles.STUDENT, 7))
                .thenReturn(List.of(s2));
        when(studentRepository.countByRoleAndGrade(UserRoles.STUDENT, 7)).thenReturn(1L);
        when(studentBadgeRepository.countBadgesByStudentIds(anyCollection())).thenReturn(List.of());

        LeaderboardDto dto = leaderboardService.getLeaderboard(2L, 7);
        assertEquals(7, dto.gradeFilter());
        assertEquals(1, dto.entries().size());
        assertEquals(1, dto.currentStudent().rank());

        ApiException ex = assertThrows(ApiException.class, () -> leaderboardService.getLeaderboard(2L, 12));
        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatus());
    }

    private Student buildStudent(Long id, String name, int grade, int points, int streak) throws Exception {
        Student s = new Student();
        Field field = Student.class.getDeclaredField("id");
        field.setAccessible(true);
        field.set(s, id);
        s.setFullName(name);
        s.setEmail(name.toLowerCase().replace(" ", "") + "@rural.edu");
        s.setGrade(grade);
        s.setTotalPoints(points);
        s.setCurrentStreak(streak);
        return s;
    }
}
