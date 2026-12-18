package com.ruraledu.repository;

import com.ruraledu.entity.StudentBadge;
import java.util.Collection;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface StudentBadgeRepository extends JpaRepository<StudentBadge, Long> {
    List<StudentBadge> findByStudentIdOrderByEarnedAtDesc(Long studentId);
    boolean existsByStudentIdAndBadgeId(Long studentId, Long badgeId);
    long countByStudentId(Long studentId);

    @Query("""
            SELECT sb.student.id, COUNT(sb) FROM StudentBadge sb
            WHERE sb.student.id IN :studentIds
            GROUP BY sb.student.id
            """)
    List<Object[]> countBadgesByStudentIds(@Param("studentIds") Collection<Long> studentIds);

    @Query("""
            SELECT sb FROM StudentBadge sb
            JOIN FETCH sb.badge b
            WHERE sb.student.id = :studentId
            ORDER BY sb.earnedAt DESC
            """)
    List<StudentBadge> findByStudentIdWithBadgeOrderByEarnedAtDesc(@Param("studentId") Long studentId);
}
