import { useCallback, useEffect, useState } from 'react';
import {
  addTeacherQuestion,
  createTeacherLesson,
  fetchSubjects,
  fetchTeacherDashboard,
  fetchTeacherLessons,
} from '../api/client';
import { clearTabCache } from '../utils/tabCache';

const GRADES = [5, 6, 7, 8, 9, 10];
const DIFFICULTIES = ['EASY', 'MEDIUM', 'HARD'];

function emptyQuestionDraft() {
  return {
    questionText: '',
    optionA: '',
    optionB: '',
    optionC: '',
    optionD: '',
    correctOption: 'A',
    difficulty: 'MEDIUM',
    explanation: '',
  };
}

export default function TeacherDashboard({ token, onContentChanged }) {
  const [gradeFilter, setGradeFilter] = useState(null);
  const [subTab, setSubTab] = useState('overview');

  const [dashboard, setDashboard] = useState(null);
  const [subjects, setSubjects] = useState([]);
  const [lessons, setLessons] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  // Lesson upload state
  const [subjectId, setSubjectId] = useState('');
  const [lessonGrade, setLessonGrade] = useState(6);
  const [lessonTitle, setLessonTitle] = useState('');
  const [lessonTopic, setLessonTopic] = useState('');
  const [lessonSummary, setLessonSummary] = useState('');
  const [lessonContent, setLessonContent] = useState('');
  const [starterQuestions, setStarterQuestions] = useState([]);
  const [lessonSaving, setLessonSaving] = useState(false);
  const [lessonMessage, setLessonMessage] = useState('');
  const [lessonError, setLessonError] = useState('');

  // Question upload state
  const [selectedLessonId, setSelectedLessonId] = useState('');
  const [questionTopic, setQuestionTopic] = useState('');
  const [questionDraft, setQuestionDraft] = useState(emptyQuestionDraft);
  const [questionSaving, setQuestionSaving] = useState(false);
  const [questionMessage, setQuestionMessage] = useState('');
  const [questionError, setQuestionError] = useState('');

  const loadTeacherData = useCallback(async () => {
    setLoading(true);
    setError('');
    try {
      const [dashData, subjectList, lessonList] = await Promise.all([
        fetchTeacherDashboard(token, gradeFilter),
        fetchSubjects(token),
        fetchTeacherLessons(token, {}),
      ]);
      setDashboard(dashData);
      setSubjects(subjectList);
      setLessons(lessonList);
      if (subjectList.length > 0) {
        setSubjectId((prev) => prev || String(subjectList[0].id));
      }
      if (lessonList.length > 0) {
        setSelectedLessonId((prev) => prev || String(lessonList[0].id));
      }
    } catch (err) {
      setError(err.message || 'Could not load teacher dashboard.');
    } finally {
      setLoading(false);
    }
  }, [token, gradeFilter]);

  useEffect(() => {
    loadTeacherData();
  }, [loadTeacherData]);

  function handleAddStarterQuestion() {
    setStarterQuestions((prev) => [...prev, emptyQuestionDraft()]);
  }

  function handleUpdateStarterQuestion(index, field, value) {
    setStarterQuestions((prev) =>
      prev.map((q, i) => (i === index ? { ...q, [field]: value } : q))
    );
  }

  function handleRemoveStarterQuestion(index) {
    setStarterQuestions((prev) => prev.filter((_, i) => i !== index));
  }

  function handleImportTextFile(event) {
    const file = event.target.files?.[0];
    if (!file) {
      return;
    }
    const reader = new FileReader();
    reader.onload = () => {
      const text = typeof reader.result === 'string' ? reader.result : '';
      if (text) {
        setLessonContent(text);
        if (!lessonTitle.trim()) {
          setLessonTitle(file.name.replace(/\.[^.]+$/, ''));
        }
      }
    };
    reader.readAsText(file);
    event.target.value = '';
  }

  async function handleCreateLesson(event) {
    event.preventDefault();
    setLessonSaving(true);
    setLessonError('');
    setLessonMessage('');
    try {
      const created = await createTeacherLesson(token, {
        subjectId: Number(subjectId),
        grade: Number(lessonGrade),
        title: lessonTitle,
        topic: lessonTopic,
        summary: lessonSummary,
        content: lessonContent,
        questions: starterQuestions.map((q) => ({
          ...q,
          topic: lessonTopic,
        })),
      });
      clearTabCache();
      setLessonMessage(
        `Uploaded "${created.title}" (Class ${created.grade} • ${created.subjectName}) with ${created.questionCount} quiz question(s).`
      );
      setLessonTitle('');
      setLessonTopic('');
      setLessonSummary('');
      setLessonContent('');
      setStarterQuestions([]);
      setSelectedLessonId(String(created.id));
      await loadTeacherData();
      if (onContentChanged) {
        onContentChanged();
      }
    } catch (err) {
      setLessonError(err.message || 'Could not upload custom lesson.');
    } finally {
      setLessonSaving(false);
    }
  }

  async function handleAddQuestion(event) {
    event.preventDefault();
    if (!selectedLessonId) {
      setQuestionError('Please select a lesson first.');
      return;
    }
    setQuestionSaving(true);
    setQuestionError('');
    setQuestionMessage('');
    try {
      const saved = await addTeacherQuestion(token, Number(selectedLessonId), {
        ...questionDraft,
        topic: questionTopic.trim() || null,
      });
      clearTabCache();
      setQuestionMessage(
        `Added custom question #${saved.id} to "${saved.lessonTitle}". Students will see it immediately in quizzes.`
      );
      setQuestionTopic('');
      setQuestionDraft(emptyQuestionDraft());
      await loadTeacherData();
      if (onContentChanged) {
        onContentChanged();
      }
    } catch (err) {
      setQuestionError(err.message || 'Could not add question.');
    } finally {
      setQuestionSaving(false);
    }
  }

  function statusBadgeClass(status) {
    if (status === 'WEAK') return 'status-badge status-weak';
    if (status === 'NEEDS_PRACTICE') return 'status-badge status-practice';
    return 'status-badge status-strong';
  }

  return (
    <section className="teacher-section">
      <section className="card">
        <div className="card-header">
          <div>
            <h2 className="card-title">Teacher Hub & Custom Content</h2>
            <p className="stat-meta">
              Monitor student performance, spot class-wide weak topics, and upload new lessons or MCQ quizzes.
            </p>
          </div>
          <button
            type="button"
            className="btn btn-outline"
            onClick={loadTeacherData}
            disabled={loading}
          >
            {loading ? 'Refreshing...' : 'Refresh'}
          </button>
        </div>

        <div className="subject-pills" role="tablist" aria-label="Teacher sections">
          <button
            type="button"
            className={`pill-btn ${subTab === 'overview' ? 'pill-btn-active' : ''}`}
            onClick={() => setSubTab('overview')}
          >
            Class Analytics ({dashboard?.totalStudents ?? 0} students)
          </button>
          <button
            type="button"
            className={`pill-btn ${subTab === 'lesson' ? 'pill-btn-active' : ''}`}
            onClick={() => setSubTab('lesson')}
          >
            Upload Custom Lesson
          </button>
          <button
            type="button"
            className={`pill-btn ${subTab === 'question' ? 'pill-btn-active' : ''}`}
            onClick={() => setSubTab('question')}
          >
            Add Quiz Question
          </button>
        </div>
      </section>

      {error && <div className="error-box">{error}</div>}

      <section className="stats-grid">
        <article className="stat-card">
          <span className="stat-label">Students</span>
          <strong className="stat-value">{dashboard?.totalStudents ?? 0}</strong>
          <span className="stat-meta">
            {gradeFilter ? `Class ${gradeFilter}` : 'Classes 5–10'}
          </span>
        </article>
        <article className="stat-card">
          <span className="stat-label">Lessons</span>
          <strong className="stat-value">{dashboard?.totalLessons ?? 0}</strong>
          <span className="stat-meta">Available to students</span>
        </article>
        <article className="stat-card">
          <span className="stat-label">Quiz Questions</span>
          <strong className="stat-value">{dashboard?.totalQuestions ?? 0}</strong>
          <span className="stat-meta">Across all lessons</span>
        </article>
        <article className="stat-card">
          <span className="stat-label">Class Accuracy</span>
          <strong className="stat-value">{dashboard?.classAverageAccuracy ?? 0}%</strong>
          <span className="stat-meta">{dashboard?.totalQuizAttempts ?? 0} quiz attempts</span>
        </article>
      </section>

      {subTab === 'overview' && (
        <>
          <section className="card">
            <div className="card-header">
              <h3 className="card-title">Filter by Class</h3>
            </div>
            <div className="subject-pills">
              <button
                type="button"
                className={`pill-btn ${gradeFilter === null ? 'pill-btn-active' : ''}`}
                onClick={() => setGradeFilter(null)}
              >
                All Classes
              </button>
              {GRADES.map((g) => (
                <button
                  key={g}
                  type="button"
                  className={`pill-btn ${gradeFilter === g ? 'pill-btn-active' : ''}`}
                  onClick={() => setGradeFilter(g)}
                >
                  Class {g}
                </button>
              ))}
            </div>
          </section>

          <section className="card">
            <div className="card-header">
              <h3 className="card-title">Class-Wide Topic Performance</h3>
            </div>
            {!dashboard?.classTopics?.length ? (
              <p className="stat-meta">
                No student quiz answers recorded yet for this class filter.
              </p>
            ) : (
              <div className="attempt-list">
                {dashboard.classTopics.map((topic) => (
                  <div key={`${topic.subjectName}-${topic.topic}`} className="list-row">
                    <div>
                      <strong>{topic.topic}</strong>
                      <div className="stat-meta">
                        {topic.subjectName} • {topic.lessonTitle} ({topic.correctAnswers}/{topic.totalAnswers} correct)
                      </div>
                    </div>
                    <div className="attempt-score">
                      <span className={statusBadgeClass(topic.status)}>
                        {topic.accuracyPercent}% • {topic.status.replace('_', ' ')}
                      </span>
                    </div>
                  </div>
                ))}
              </div>
            )}
          </section>

          <section className="card">
            <div className="card-header">
              <h3 className="card-title">Student Progress</h3>
            </div>
            {!dashboard?.students?.length ? (
              <p className="stat-meta">No students registered in this class filter yet.</p>
            ) : (
              <div className="teacher-table-wrap">
                <table className="teacher-table">
                  <thead>
                    <tr>
                      <th>Student</th>
                      <th>Class</th>
                      <th>Points</th>
                      <th>Streak</th>
                      <th>Quizzes</th>
                      <th>Accuracy</th>
                      <th>Needs Help In</th>
                    </tr>
                  </thead>
                  <tbody>
                    {dashboard.students.map((st) => (
                      <tr key={st.id}>
                        <td>
                          <strong>{st.fullName}</strong>
                          <div className="stat-meta">{st.email}</div>
                        </td>
                        <td>Class {st.grade}</td>
                        <td>{st.totalPoints}</td>
                        <td>{st.currentStreak}d</td>
                        <td>{st.quizzesCompleted}</td>
                        <td>{st.accuracyPercent}%</td>
                        <td>
                          {st.topWeakTopic ? (
                            <span className="status-badge status-weak">
                              {st.topWeakTopic} ({st.weakTopicCount})
                            </span>
                          ) : (
                            <span className="stat-meta">On track</span>
                          )}
                        </td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
            )}
          </section>
        </>
      )}

      {subTab === 'lesson' && (
        <section className="card">
          <div className="card-header">
            <div>
              <h3 className="card-title">Upload Custom Lesson</h3>
              <p className="stat-meta">
                Create a new lesson or import notes from a .txt / .md file. Optionally attach starter quiz questions.
              </p>
            </div>
          </div>

          <form onSubmit={handleCreateLesson} className="form">
            <div className="stats-grid">
              <div className="field">
                <label htmlFor="teacher-subject">Subject</label>
                <select
                  id="teacher-subject"
                  value={subjectId}
                  onChange={(e) => setSubjectId(e.target.value)}
                  required
                >
                  {subjects.map((sub) => (
                    <option key={sub.id} value={sub.id}>
                      {sub.name}
                    </option>
                  ))}
                </select>
              </div>
              <div className="field">
                <label htmlFor="teacher-grade">Class (5–10)</label>
                <select
                  id="teacher-grade"
                  value={lessonGrade}
                  onChange={(e) => setLessonGrade(Number(e.target.value))}
                >
                  {GRADES.map((g) => (
                    <option key={g} value={g}>
                      Class {g}
                    </option>
                  ))}
                </select>
              </div>
            </div>

            <div className="field">
              <label htmlFor="teacher-lesson-title">Lesson Title</label>
              <input
                id="teacher-lesson-title"
                type="text"
                value={lessonTitle}
                onChange={(e) => setLessonTitle(e.target.value)}
                placeholder="e.g. Water Conservation in Villages"
                required
              />
            </div>

            <div className="field">
              <label htmlFor="teacher-lesson-topic">Topic</label>
              <input
                id="teacher-lesson-topic"
                type="text"
                value={lessonTopic}
                onChange={(e) => setLessonTopic(e.target.value)}
                placeholder="e.g. Water Cycle & Conservation"
                required
              />
            </div>

            <div className="field">
              <label htmlFor="teacher-lesson-summary">Short Summary (optional)</label>
              <input
                id="teacher-lesson-summary"
                type="text"
                value={lessonSummary}
                onChange={(e) => setLessonSummary(e.target.value)}
                placeholder="1-sentence overview for students"
              />
            </div>

            <div className="field">
              <div className="field-label-row">
                <label htmlFor="teacher-lesson-content">Lesson Content</label>
                <label className="btn btn-outline btn-compact file-upload-btn">
                  Import .txt / .md
                  <input
                    type="file"
                    accept=".txt,.md,text/plain,text/markdown"
                    onChange={handleImportTextFile}
                    hidden
                  />
                </label>
              </div>
              <textarea
                id="teacher-lesson-content"
                rows={6}
                value={lessonContent}
                onChange={(e) => setLessonContent(e.target.value)}
                placeholder="Write or paste the full lesson explanation here..."
                required
              />
            </div>

            <div className="starter-questions-header">
              <strong>Starter Quiz Questions ({starterQuestions.length})</strong>
              <button
                type="button"
                className="btn btn-outline btn-compact"
                onClick={handleAddStarterQuestion}
              >
                + Add Starter Question
              </button>
            </div>

            {starterQuestions.map((q, idx) => (
              <div key={idx} className="inline-question-card">
                <div className="card-header">
                  <strong>Question {idx + 1}</strong>
                  <button
                    type="button"
                    className="btn btn-outline btn-compact"
                    onClick={() => handleRemoveStarterQuestion(idx)}
                  >
                    Remove
                  </button>
                </div>
                <div className="field">
                  <label>Question Text</label>
                  <input
                    type="text"
                    value={q.questionText}
                    onChange={(e) => handleUpdateStarterQuestion(idx, 'questionText', e.target.value)}
                    required
                  />
                </div>
                <div className="stats-grid">
                  {['A', 'B', 'C', 'D'].map((opt) => (
                    <div key={opt} className="field">
                      <label>Option {opt}</label>
                      <input
                        type="text"
                        value={q[`option${opt}`]}
                        onChange={(e) =>
                          handleUpdateStarterQuestion(idx, `option${opt}`, e.target.value)
                        }
                        required
                      />
                    </div>
                  ))}
                </div>
                <div className="stats-grid">
                  <div className="field">
                    <label>Correct Option</label>
                    <select
                      value={q.correctOption}
                      onChange={(e) =>
                        handleUpdateStarterQuestion(idx, 'correctOption', e.target.value)
                      }
                    >
                      {['A', 'B', 'C', 'D'].map((opt) => (
                        <option key={opt} value={opt}>
                          Option {opt}
                        </option>
                      ))}
                    </select>
                  </div>
                  <div className="field">
                    <label>Difficulty</label>
                    <select
                      value={q.difficulty}
                      onChange={(e) =>
                        handleUpdateStarterQuestion(idx, 'difficulty', e.target.value)
                      }
                    >
                      {DIFFICULTIES.map((diff) => (
                        <option key={diff} value={diff}>
                          {diff}
                        </option>
                      ))}
                    </select>
                  </div>
                </div>
                <div className="field">
                  <label>Explanation (optional)</label>
                  <input
                    type="text"
                    value={q.explanation}
                    onChange={(e) =>
                      handleUpdateStarterQuestion(idx, 'explanation', e.target.value)
                    }
                  />
                </div>
              </div>
            ))}

            {lessonError && <div className="error-box">{lessonError}</div>}
            {lessonMessage && <div className="success-box">{lessonMessage}</div>}

            <button type="submit" className="btn btn-full" disabled={lessonSaving}>
              {lessonSaving ? 'Uploading Lesson...' : 'Publish Custom Lesson'}
            </button>
          </form>
        </section>
      )}

      {subTab === 'question' && (
        <section className="card">
          <div className="card-header">
            <div>
              <h3 className="card-title">Add MCQ Question to Lesson</h3>
              <p className="stat-meta">
                Expand any existing or custom lesson quiz with additional practice questions.
              </p>
            </div>
          </div>

          <form onSubmit={handleAddQuestion} className="form">
            <div className="field">
              <label htmlFor="target-lesson">Select Lesson</label>
              <select
                id="target-lesson"
                value={selectedLessonId}
                onChange={(e) => setSelectedLessonId(e.target.value)}
                required
              >
                {lessons.map((l) => (
                  <option key={l.id} value={l.id}>
                    Class {l.grade} • {l.subjectName} — {l.title} ({l.questionCount} questions)
                  </option>
                ))}
              </select>
            </div>

            <div className="field">
              <label htmlFor="q-topic">Topic Override (optional)</label>
              <input
                id="q-topic"
                type="text"
                value={questionTopic}
                onChange={(e) => setQuestionTopic(e.target.value)}
                placeholder="Leave blank to use lesson topic"
              />
            </div>

            <div className="field">
              <label htmlFor="q-text">Question Text</label>
              <textarea
                id="q-text"
                rows={3}
                value={questionDraft.questionText}
                onChange={(e) =>
                  setQuestionDraft((prev) => ({ ...prev, questionText: e.target.value }))
                }
                placeholder="Type the multiple-choice question..."
                required
              />
            </div>

            <div className="stats-grid">
              {['A', 'B', 'C', 'D'].map((opt) => (
                <div key={opt} className="field">
                  <label htmlFor={`q-opt-${opt}`}>Option {opt}</label>
                  <input
                    id={`q-opt-${opt}`}
                    type="text"
                    value={questionDraft[`option${opt}`]}
                    onChange={(e) =>
                      setQuestionDraft((prev) => ({
                        ...prev,
                        [`option${opt}`]: e.target.value,
                      }))
                    }
                    required
                  />
                </div>
              ))}
            </div>

            <div className="stats-grid">
              <div className="field">
                <label htmlFor="q-correct">Correct Option</label>
                <select
                  id="q-correct"
                  value={questionDraft.correctOption}
                  onChange={(e) =>
                    setQuestionDraft((prev) => ({ ...prev, correctOption: e.target.value }))
                  }
                >
                  {['A', 'B', 'C', 'D'].map((opt) => (
                    <option key={opt} value={opt}>
                      Option {opt}
                    </option>
                  ))}
                </select>
              </div>
              <div className="field">
                <label htmlFor="q-difficulty">Difficulty</label>
                <select
                  id="q-difficulty"
                  value={questionDraft.difficulty}
                  onChange={(e) =>
                    setQuestionDraft((prev) => ({ ...prev, difficulty: e.target.value }))
                  }
                >
                  {DIFFICULTIES.map((diff) => (
                    <option key={diff} value={diff}>
                      {diff}
                    </option>
                  ))}
                </select>
              </div>
            </div>

            <div className="field">
              <label htmlFor="q-explanation">Answer Explanation (optional)</label>
              <input
                id="q-explanation"
                type="text"
                value={questionDraft.explanation}
                onChange={(e) =>
                  setQuestionDraft((prev) => ({ ...prev, explanation: e.target.value }))
                }
                placeholder="Explain why the answer is correct"
              />
            </div>

            {questionError && <div className="error-box">{questionError}</div>}
            {questionMessage && <div className="success-box">{questionMessage}</div>}

            <button type="submit" className="btn btn-full" disabled={questionSaving}>
              {questionSaving ? 'Saving Question...' : 'Add Question to Lesson'}
            </button>
          </form>
        </section>
      )}
    </section>
  );
}
