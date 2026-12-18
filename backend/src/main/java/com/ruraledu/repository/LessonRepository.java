package com.ruraledu.repository;

import com.ruraledu.entity.Lesson;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface LessonRepository extends JpaRepository<Lesson, Long> {
    List<Lesson> findBySubjectIdAndGradeOrderByOrderIndexAsc(Long subjectId, Integer grade);
    List<Lesson> findByGradeOrderBySubjectIdAscOrderIndexAsc(Integer grade);
    long countByGrade(Integer grade);

    @Query("""
            SELECT l FROM Lesson l
            JOIN FETCH l.subject s
            WHERE l.grade = :grade
            ORDER BY s.id ASC, l.orderIndex ASC
            """)
    List<Lesson> findByGradeWithSubject(@Param("grade") Integer grade);

    @Query("""
            SELECT l FROM Lesson l
            JOIN FETCH l.subject s
            WHERE l.grade = :grade AND s.id = :subjectId
            ORDER BY l.orderIndex ASC
            """)
    List<Lesson> findByGradeAndSubjectIdWithSubject(
            @Param("grade") Integer grade,
            @Param("subjectId") Long subjectId);

    @Query("""
            SELECT l FROM Lesson l
            JOIN FETCH l.subject s
            WHERE l.id = :lessonId
            """)
    Optional<Lesson> findByIdWithSubject(@Param("lessonId") Long lessonId);

    @Query("""
            SELECT l FROM Lesson l
            JOIN FETCH l.subject s
            ORDER BY l.grade ASC, s.id ASC, l.orderIndex ASC, l.id ASC
            """)
    List<Lesson> findAllWithSubjectOrderByGradeAndOrderIndex();

    @Query("""
            SELECT COALESCE(MAX(l.orderIndex), 0) FROM Lesson l
            WHERE l.subject.id = :subjectId AND l.grade = :grade
            """)
    Integer findMaxOrderIndexBySubjectIdAndGrade(
            @Param("subjectId") Long subjectId,
            @Param("grade") Integer grade);

    boolean existsBySubjectIdAndGradeAndTitleIgnoreCase(Long subjectId, Integer grade, String title);
}
