package com.ruraledu.repository;

import com.ruraledu.entity.Question;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface QuestionRepository extends JpaRepository<Question, Long> {
    List<Question> findByLessonIdOrderByIdAsc(Long lessonId);

    @Query("""
            SELECT q.lesson.id, COUNT(q) FROM Question q
            GROUP BY q.lesson.id
            """)
    List<Object[]> countQuestionsGroupedByLessonId();
}
