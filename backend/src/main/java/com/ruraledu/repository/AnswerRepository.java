package com.ruraledu.repository;

import com.ruraledu.entity.Answer;
import java.util.Collection;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface AnswerRepository extends JpaRepository<Answer, Long> {
    List<Answer> findByAttemptId(Long attemptId);
    List<Answer> findByAttemptStudentId(Long studentId);

    @Query("""
            SELECT a FROM Answer a
            JOIN FETCH a.question q
            WHERE a.attempt.id = :attemptId
            ORDER BY q.id ASC
            """)
    List<Answer> findByAttemptIdWithQuestionOrderByQuestionIdAsc(@Param("attemptId") Long attemptId);

    @Query("""
            SELECT a FROM Answer a
            JOIN FETCH a.question q
            JOIN FETCH q.lesson l
            JOIN FETCH l.subject s
            WHERE a.attempt.student.id = :studentId
            ORDER BY a.answeredAt DESC, a.id DESC
            """)
    List<Answer> findByStudentIdWithQuestionLessonAndSubjectOrderByAnsweredAtDesc(@Param("studentId") Long studentId);

    @Query("""
            SELECT a FROM Answer a
            JOIN FETCH a.attempt att
            JOIN FETCH att.student st
            JOIN FETCH a.question q
            JOIN FETCH q.lesson l
            JOIN FETCH l.subject s
            WHERE st.id IN :studentIds
            """)
    List<Answer> findByStudentIdsWithQuestionLessonAndSubject(@Param("studentIds") Collection<Long> studentIds);
}
