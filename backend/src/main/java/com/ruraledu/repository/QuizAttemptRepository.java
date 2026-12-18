package com.ruraledu.repository;

import com.ruraledu.entity.QuizAttempt;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface QuizAttemptRepository extends JpaRepository<QuizAttempt, Long> {
    List<QuizAttempt> findByStudentIdOrderByCompletedAtDesc(Long studentId);
    long countByStudentId(Long studentId);

    @Query("""
            SELECT COUNT(qa) FROM QuizAttempt qa
            WHERE qa.student.id = :studentId AND qa.score = qa.totalQuestions AND qa.totalQuestions > 0
            """)
    long countPerfectAttemptsByStudentId(@Param("studentId") Long studentId);

    @Query("""
            SELECT DISTINCT qa.lesson.id FROM QuizAttempt qa
            WHERE qa.student.id = :studentId
            """)
    Set<Long> findCompletedLessonIdsByStudentId(@Param("studentId") Long studentId);

    @Query("""
            SELECT qa FROM QuizAttempt qa
            JOIN FETCH qa.lesson l
            JOIN FETCH l.subject s
            WHERE qa.student.id = :studentId
            ORDER BY qa.completedAt DESC
            """)
    List<QuizAttempt> findByStudentIdWithLessonAndSubjectOrderByCompletedAtDesc(@Param("studentId") Long studentId);

    @Query("""
            SELECT qa FROM QuizAttempt qa
            JOIN FETCH qa.student st
            JOIN FETCH qa.lesson l
            JOIN FETCH l.subject s
            WHERE qa.id = :attemptId AND st.id = :studentId
            """)
    Optional<QuizAttempt> findByIdAndStudentIdWithLessonAndSubject(
            @Param("attemptId") Long attemptId,
            @Param("studentId") Long studentId);

    @Query("""
            SELECT qa.student.id, COUNT(qa) FROM QuizAttempt qa
            WHERE qa.student.id IN :studentIds
            GROUP BY qa.student.id
            """)
    List<Object[]> countAttemptsByStudentIds(@Param("studentIds") Collection<Long> studentIds);
}
