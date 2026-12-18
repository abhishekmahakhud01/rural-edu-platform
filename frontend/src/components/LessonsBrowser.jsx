import { useCallback, useEffect, useState } from 'react';
import { fetchLessonDetail, fetchLessons, fetchSubjects } from '../api/client';
import { getCachedValue, setCachedValue } from '../utils/tabCache';
import QuizView from './QuizView';
import SpeakButton from './SpeakButton';

const GRADES = [5, 6, 7, 8, 9, 10];

export default function LessonsBrowser({
  token,
  defaultGrade,
  initialSubjectId = null,
  initialLessonId = null,
  language = 'en',
  onQuizCompleted,
}) {
  const [selectedGrade, setSelectedGrade] = useState(defaultGrade || 6);
  const [selectedSubjectId, setSelectedSubjectId] = useState(initialSubjectId);
  const [subjects, setSubjects] = useState(() => getCachedValue(token, 'subjects') || []);
  const [lessons, setLessons] = useState(
    () => getCachedValue(token, `lessons:${defaultGrade || 6}:${initialSubjectId ?? 'all'}`) || []
  );
  const [activeLesson, setActiveLesson] = useState(null);
  const [quizLessonId, setQuizLessonId] = useState(null);
  const [loading, setLoading] = useState(
    () => !getCachedValue(token, `lessons:${defaultGrade || 6}:${initialSubjectId ?? 'all'}`)
  );
  const [lessonLoading, setLessonLoading] = useState(false);
  const [error, setError] = useState('');

  useEffect(() => {
    if (defaultGrade) {
      setSelectedGrade(defaultGrade);
    }
  }, [defaultGrade]);

  useEffect(() => {
    setSelectedSubjectId(initialSubjectId);
  }, [initialSubjectId]);

  const handleOpenLesson = useCallback(async (lessonId) => {
    setLessonLoading(true);
    setError('');
    try {
      const detail = await fetchLessonDetail(token, lessonId);
      setActiveLesson(detail);
      setQuizLessonId(null);
    } catch (err) {
      setError(err.message || 'Could not open lesson.');
    } finally {
      setLessonLoading(false);
    }
  }, [token]);

  useEffect(() => {
    if (initialLessonId) {
      handleOpenLesson(initialLessonId);
    }
  }, [initialLessonId, handleOpenLesson]);

  useEffect(() => {
    let cancelled = false;
    fetchSubjects(token)
      .then((data) => {
        if (!cancelled) {
          setSubjects(data);
          setCachedValue(token, 'subjects', data);
        }
      })
      .catch((err) => {
        if (!cancelled) {
          setError(err.message || 'Could not load subjects.');
        }
      });
    return () => {
      cancelled = true;
    };
  }, [token]);

  const loadLessons = useCallback(async () => {
    const cacheKey = `lessons:${selectedGrade}:${selectedSubjectId ?? 'all'}`;
    const cached = getCachedValue(token, cacheKey);
    if (cached) {
      setLessons(cached);
    }
    setLoading(!cached);
    setError('');
    try {
      const data = await fetchLessons(token, {
        grade: selectedGrade,
        subjectId: selectedSubjectId,
      });
      setLessons(data);
      setCachedValue(token, cacheKey, data);
    } catch (err) {
      setError(err.message || 'Could not load lessons.');
    } finally {
      setLoading(false);
    }
  }, [token, selectedGrade, selectedSubjectId]);

  useEffect(() => {
    loadLessons();
  }, [loadLessons]);

  function handleQuizSaved(result) {
    loadLessons();
    if (activeLesson && activeLesson.id === result.lessonId) {
      setActiveLesson((prev) => (prev ? { ...prev, completed: true } : prev));
    }
    if (onQuizCompleted) {
      onQuizCompleted(result);
    }
  }

  if (quizLessonId) {
    return (
      <QuizView
        token={token}
        lessonId={quizLessonId}
        onBack={() => setQuizLessonId(null)}
        onQuizCompleted={handleQuizSaved}
      />
    );
  }

  if (activeLesson) {
    return (
      <section className="card">
        <div className="card-header">
          <button
            type="button"
            className="btn btn-outline"
            onClick={() => setActiveLesson(null)}
          >
            &larr; Back to Lessons
          </button>
          <span className={`pill ${activeLesson.completed ? 'pill-up' : 'pill-loading'}`}>
            {activeLesson.completed ? 'Completed' : 'In Progress'}
          </span>
        </div>

        <div className="lesson-meta">
          <span className="badge">{activeLesson.subjectName}</span>
          <span className="pill pill-neutral">Class {activeLesson.grade}</span>
          <span className="pill pill-neutral">Topic: {activeLesson.topic}</span>
          <SpeakButton
            text={`${activeLesson.title}. ${activeLesson.summary || ''} ${activeLesson.content}`}
            language="en"
            label="Read Lesson"
            compact
          />
        </div>

        <h2 className="lesson-title">{activeLesson.title}</h2>
        {activeLesson.summary && <p className="lesson-summary">{activeLesson.summary}</p>}
        <div className="lesson-body">{activeLesson.content}</div>

        <div className="lesson-footer">
          <button
            type="button"
            className="btn btn-full"
            onClick={() => setQuizLessonId(activeLesson.id)}
          >
            Take Lesson Quiz
          </button>
        </div>
      </section>
    );
  }

  return (
    <section className="lessons-section">
      <div className="card">
        <div className="card-header">
          <div>
            <h2 className="card-title">Browse Subjects &amp; Lessons</h2>
            <p className="stat-meta">Select a class and subject to open a lesson or take a quiz.</p>
          </div>
          <div className="grade-picker">
            <label htmlFor="lesson-grade-select" className="stat-label">
              Class
            </label>
            <select
              id="lesson-grade-select"
              value={selectedGrade}
              onChange={(e) => setSelectedGrade(Number(e.target.value))}
            >
              {GRADES.map((g) => (
                <option key={g} value={g}>
                  Class {g}
                </option>
              ))}
            </select>
          </div>
        </div>

        <div className="subject-pills" role="tablist" aria-label="Subjects">
          <button
            type="button"
            className={`pill-btn ${selectedSubjectId === null ? 'pill-btn-active' : ''}`}
            onClick={() => setSelectedSubjectId(null)}
          >
            All Subjects
          </button>
          {subjects.map((subject) => (
            <button
              key={subject.id}
              type="button"
              className={`pill-btn ${selectedSubjectId === subject.id ? 'pill-btn-active' : ''}`}
              onClick={() => setSelectedSubjectId(subject.id)}
            >
              {subject.name}
            </button>
          ))}
        </div>
      </div>

      {error && <div className="error-box">{error}</div>}

      {loading ? (
        <section className="card">
          <p className="subtitle">Loading Class {selectedGrade} lessons...</p>
        </section>
      ) : lessons.length === 0 ? (
        <section className="card">
          <p className="subtitle">No lessons found for this filter.</p>
        </section>
      ) : (
        <div className="lesson-grid">
          {lessons.map((lesson) => (
            <article key={lesson.id} className="card lesson-card">
              <div className="card-header">
                <span className="badge">{lesson.subjectName}</span>
                <span className={`pill ${lesson.completed ? 'pill-up' : 'pill-neutral'}`}>
                  {lesson.completed ? 'Completed' : `Class ${lesson.grade}`}
                </span>
              </div>
              <h3 className="lesson-card-title">{lesson.title}</h3>
              <p className="stat-meta">Topic: {lesson.topic}</p>
              <p className="lesson-card-summary">{lesson.summary}</p>
              <div className="banner-actions">
                <button
                  type="button"
                  className="btn"
                  style={{ flex: 1 }}
                  disabled={lessonLoading}
                  onClick={() => handleOpenLesson(lesson.id)}
                >
                  {lessonLoading ? 'Opening...' : 'Open Lesson'}
                </button>
                <button
                  type="button"
                  className="btn btn-outline"
                  onClick={() => setQuizLessonId(lesson.id)}
                >
                  Take Quiz
                </button>
              </div>
            </article>
          ))}
        </div>
      )}
    </section>
  );
}
