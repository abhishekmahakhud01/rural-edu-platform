package com.ruraledu.repository;

import com.ruraledu.entity.AiPracticeQuestion;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AiPracticeQuestionRepository extends JpaRepository<AiPracticeQuestion, Long> {
    List<AiPracticeQuestion> findBySessionIdOrderByIdAsc(Long sessionId);
}
