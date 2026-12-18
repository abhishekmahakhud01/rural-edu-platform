package com.ruraledu.repository;

import com.ruraledu.entity.AiPracticeSession;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AiPracticeSessionRepository extends JpaRepository<AiPracticeSession, Long> {
    Optional<AiPracticeSession> findByIdAndStudentId(Long id, Long studentId);
}
