package com.ruraledu.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.when;

import com.ruraledu.dto.CreateLessonRequest;
import com.ruraledu.dto.CreateQuestionRequest;
import com.ruraledu.dto.TeacherDashboardDto;
import com.ruraledu.dto.TeacherLessonDto;
import com.ruraledu.dto.TeacherQuestionDto;
import com.ruraledu.entity.Answer;
import com.ruraledu.entity.Lesson;
import com.ruraledu.entity.Question;
import com.ruraledu.entity.QuizAttempt;
import com.ruraledu.entity.Student;
import com.ruraledu.entity.Subject;
import com.ruraledu.exception.ApiException;
import com.ruraledu.repository.AnswerRepository;
import com.ruraledu.repository.LessonRepository;
import com.ruraledu.repository.QuestionRepository;
import com.ruraledu.repository.QuizAttemptRepository;
import com.ruraledu.repository.StudentRepository;
import com.ruraledu.repository.SubjectRepository;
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
class TeacherServiceTest {

    @Mock
    private StudentRepository studentRepository;
    @Mock
    private SubjectRepository subjectRepository;
    @Mock
    private LessonRepository lessonRepository;
    @Mock
    private QuestionRepository questionRepository;
    @Mock
    private QuizAttemptRepository quizAttemptRepository;
    @Mock
    private AnswerRepository answerRepository;

    private TeacherService teacherService;

    @BeforeEach
    void setUp() {
        teacherService = new TeacherService(
                studentRepository,
                subjectRepository,
                lessonRepository,
                questionRepository,
                quizAttemptRepository,
                answerRepository);
    }

    @Test
    void getDashboardComputesStudentAccuracyAndClassWeakTopics() throws Exception {
        Student asha = buildStudent(1L, "Asha Devi", 6, 85, 3);
        Student ravi = buildStudent(2L, "Ravi Kumar", 6, 40, 1);

        Subject math = new Subject();
        setId(math, 1L);
        math.setName("Mathematics");

        Lesson fractions = new Lesson();
        setId(fractions, 10L);
        fractions.setSubject(math);
        fractions.setGrade(6);
        fractions.setTitle("Understanding Fractions");
        fractions.setTopic("Fractions");

        Question q1 = new Question();
        setId(q1, 101L);
        q1.setLesson(fractions);
        q1.setTopic("Fractions");

        Answer a1 = buildAnswer(asha, q1, true);
        Answer a2 = buildAnswer(ravi, q1, false);
        Answer a3 = buildAnswer(ravi, q1, false);

        when(studentRepository.findByRoleAndGradeOrderByTotalPointsDescCreatedAtAsc(UserRoles.STUDENT, 6))
                .thenReturn(List.of(asha, ravi));
        when(lessonRepository.countByGrade(6)).thenReturn(6L);
        when(questionRepository.count()).thenReturn(108L);
        when(quizAttemptRepository.countAttemptsByStudentIds(List.of(1L, 2L)))
                .thenReturn(List.of(new Object[]{1L, 2L}, new Object[]{2L, 1L}));
        when(answerRepository.findByStudentIdsWithQuestionLessonAndSubject(List.of(1L, 2L)))
                .thenReturn(List.of(a1, a2, a3));

        TeacherDashboardDto dto = teacherService.getDashboard(6);

        assertEquals(6, dto.gradeFilter());
        assertEquals(2L, dto.totalStudents());
        assertEquals(3L, dto.totalQuizAttempts());
        assertEquals(33, dto.classAverageAccuracy());

        assertEquals("Asha Devi", dto.students().get(0).fullName());
        assertEquals(100, dto.students().get(0).accuracyPercent());
        assertEquals(0, dto.students().get(0).weakTopicCount());

        assertEquals("Ravi Kumar", dto.students().get(1).fullName());
        assertEquals(0, dto.students().get(1).accuracyPercent());
        assertEquals(1, dto.students().get(1).weakTopicCount());
        assertEquals("Fractions", dto.students().get(1).topWeakTopic());

        assertEquals(1, dto.classTopics().size());
        assertEquals("WEAK", dto.classTopics().get(0).status());
        assertEquals(33, dto.classTopics().get(0).accuracyPercent());
    }

    @Test
    void createLessonSavesLessonAndInitialQuestions() throws Exception {
        Subject science = new Subject();
        setId(science, 2L);
        science.setName("Science");

        when(subjectRepository.findById(2L)).thenReturn(Optional.of(science));
        when(lessonRepository.existsBySubjectIdAndGradeAndTitleIgnoreCase(2L, 7, "Solar Energy Basics"))
                .thenReturn(false);
        when(lessonRepository.findMaxOrderIndexBySubjectIdAndGrade(2L, 7)).thenReturn(2);
        when(lessonRepository.save(any(Lesson.class))).thenAnswer(inv -> {
            Lesson l = inv.getArgument(0);
            setId(l, 55L);
            return l;
        });
        when(questionRepository.saveAll(anyList())).thenAnswer(inv -> inv.getArgument(0));

        CreateQuestionRequest qReq = new CreateQuestionRequest(
                null,
                "Which energy comes directly from the sun?",
                "Solar",
                "Coal",
                "Diesel",
                "Nuclear",
                "a",
                "Sunlight provides solar energy.",
                "easy"
        );
        CreateLessonRequest request = new CreateLessonRequest(
                2L,
                7,
                "Solar Energy Basics",
                "Renewable Energy",
                "Intro to solar panels",
                "Solar panels turn sunlight into electricity for rural homes.",
                List.of(qReq)
        );

        TeacherLessonDto created = teacherService.createLesson(request);

        assertEquals(55L, created.id());
        assertEquals("Science", created.subjectName());
        assertEquals(3, created.orderIndex());
        assertEquals(1L, created.questionCount());
    }

    @Test
    void createLessonRejectsDuplicateTitleAndAddQuestionSavesSuccessfully() throws Exception {
        Subject math = new Subject();
        setId(math, 1L);
        math.setName("Mathematics");

        when(subjectRepository.findById(1L)).thenReturn(Optional.of(math));
        when(lessonRepository.existsBySubjectIdAndGradeAndTitleIgnoreCase(1L, 6, "Fractions"))
                .thenReturn(true);

        CreateLessonRequest dup = new CreateLessonRequest(1L, 6, "Fractions", "Fractions", null, "Text", List.of());
        ApiException ex = assertThrows(ApiException.class, () -> teacherService.createLesson(dup));
        assertEquals(HttpStatus.CONFLICT, ex.getStatus());

        Lesson lesson = new Lesson();
        setId(lesson, 10L);
        lesson.setSubject(math);
        lesson.setGrade(6);
        lesson.setTitle("Fractions");
        lesson.setTopic("Fractions");

        when(lessonRepository.findByIdWithSubject(10L)).thenReturn(Optional.of(lesson));
        when(questionRepository.save(any(Question.class))).thenAnswer(inv -> {
            Question q = inv.getArgument(0);
            setId(q, 200L);
            return q;
        });

        CreateQuestionRequest qReq = new CreateQuestionRequest(
                null, "What is 1/2 + 1/2?", "1", "2", "1/4", "0", "a", "Two halves make 1.", "easy");
        TeacherQuestionDto saved = teacherService.addQuestionToLesson(10L, qReq);

        assertEquals(200L, saved.id());
        assertEquals("A", saved.correctOption());
        assertEquals("EASY", saved.difficulty());
        assertEquals("Fractions", saved.topic());
    }

    private Student buildStudent(Long id, String name, int grade, int points, int streak) throws Exception {
        Student s = new Student();
        setId(s, id);
        s.setFullName(name);
        s.setEmail(name.toLowerCase().replace(" ", "") + "@rural.edu");
        s.setGrade(grade);
        s.setTotalPoints(points);
        s.setCurrentStreak(streak);
        s.setRole(UserRoles.STUDENT);
        return s;
    }

    private Answer buildAnswer(Student student, Question question, boolean correct) {
        QuizAttempt attempt = new QuizAttempt();
        attempt.setStudent(student);
        attempt.setLesson(question.getLesson());
        Answer answer = new Answer();
        answer.setAttempt(attempt);
        answer.setQuestion(question);
        answer.setIsCorrect(correct);
        answer.setSelectedOption(correct ? "A" : "B");
        return answer;
    }

    private void setId(Object target, Long id) throws Exception {
        Field idField = target.getClass().getDeclaredField("id");
        idField.setAccessible(true);
        idField.set(target, id);
    }
}
