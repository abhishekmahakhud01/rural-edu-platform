package com.ruraledu.repository;

import com.ruraledu.entity.PointsTransaction;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PointsTransactionRepository extends JpaRepository<PointsTransaction, Long> {
    List<PointsTransaction> findByStudentIdOrderByCreatedAtDesc(Long studentId);
}
