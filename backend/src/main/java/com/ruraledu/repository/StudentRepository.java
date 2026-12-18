package com.ruraledu.repository;

import com.ruraledu.entity.Student;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface StudentRepository extends JpaRepository<Student, Long> {
    Optional<Student> findByEmailIgnoreCase(String email);
    boolean existsByEmailIgnoreCase(String email);
    List<Student> findTop50ByOrderByTotalPointsDescCreatedAtAsc();
    List<Student> findTop50ByGradeOrderByTotalPointsDescCreatedAtAsc(Integer grade);
    List<Student> findTop50ByRoleOrderByTotalPointsDescCreatedAtAsc(String role);
    List<Student> findTop50ByRoleAndGradeOrderByTotalPointsDescCreatedAtAsc(String role, Integer grade);
    List<Student> findByRoleOrderByTotalPointsDescCreatedAtAsc(String role);
    List<Student> findByRoleAndGradeOrderByTotalPointsDescCreatedAtAsc(String role, Integer grade);
    long countByTotalPointsGreaterThan(Integer totalPoints);
    long countByGradeAndTotalPointsGreaterThan(Integer grade, Integer totalPoints);
    long countByGrade(Integer grade);
    long countByRole(String role);
    long countByRoleAndGrade(String role, Integer grade);
    long countByRoleAndTotalPointsGreaterThan(String role, Integer totalPoints);
    long countByRoleAndGradeAndTotalPointsGreaterThan(String role, Integer grade, Integer totalPoints);
}
