import { useCallback, useEffect, useState } from 'react';
import { fetchQuiz, submitQuiz } from '../api/client';
import SpeakButton from './SpeakButton';

const OPTION_KEYS = [
  { key: 'A', field: 'optionA' },
  { key: 'B', field: 'optionB' },
  { key: 'C', field: 'optionC' },
  { key: 'D', field: 'optionD' },
];

export default function QuizView({ token, lessonId, onBack, onQuizCompleted }) {
  const [quiz, setQuiz] = useState(null);
  const [selected, setSelected] = useState({});
  const [result, setResult] = useState(null);
  const [loading, setLoading] = useState(true);
  const [submitting, setSubmitting] = useState(false);
  const [error, setError] = useState('');

  const loadQuiz = useCallback(async () => {
    setLoading(true);
    setError('');
    setResult(null);
    setSelected({});
    try {
      const data = await fetchQuiz(token, lessonId);
      setQuiz(data);
    } catch (err) {
      setError(err.message || 'Could not load quiz.');
    } finally {
      setLoading(false);
    }
  }, [token, lessonId]);

  useEffect(() => {
    loadQuiz();
  }, [loadQuiz]);

  function handleSelect(questionId, optionKey) {
    setSelected((prev) => ({ ...prev, [questionId]: optionKey }));
  }

  async function handleSubmit(event) {
    event.preventDefault();
    if (!quiz) {
      return;
    }

    const answers = quiz.questions.map((q) => ({
      questionId: q.id,
      selectedOption: selected[q.id] || '',
    }));

    if (answers.some((a) => !a.selectedOption)) {
      setError('Please answer every question before submitting.');
      return;
    }

    setSubmitting(true);
    setError('');
    try {
      const res = await submitQuiz(token, lessonId, answers);
      setResult(res);
      if (onQuizCompleted) {
        onQuizCompleted(res);
      }
    } catch (err) {
      setError(err.message || 'Could not submit quiz.');
    } finally {
      setSubmitting(false);
    }
  }

  if (loading) {
    return (
      <section className="card">
        <p className="subtitle">Loading quiz questions...</p>
      </section>
    );
  }

  if (error && !quiz) {
    return (
      <section className="card">
        <div className="error-box">{error}</div>
        <button type="button" className="btn btn-outline" onClick={onBack}>
          &larr; Back to Lesson
        </button>
      </section>
    );
  }

  if (!quiz) {
    return null;
  }

  if (result) {
    return (
      <section className="card">
        <div className="card-header">
          <button type="button" className="btn btn-outline" onClick={onBack}>
            &larr; Back to Lesson
          </button>
          <button type="button" className="btn" onClick={loadQuiz}>
            Retake Quiz
          </button>
        </div>

        <div className="result-banner">
          <div className="lesson-meta">
            <span className="badge">{result.subjectName} • {result.topic}</span>
            <span className="pill pill-up">+{result.pointsEarned} pts earned</span>
            <span className="pill pill-neutral">Streak: {result.currentStreak} day(s)</span>
          </div>
          <h2 className="result-score">
            Score: {result.score} / {result.totalQuestions} ({result.scorePercent}%)
          </h2>
          <p className="subtitle">
            Total points: <strong>{result.totalPoints}</strong> •{' '}
            {result.score === result.totalQuestions
              ? 'Excellent work! Perfect score bonus (+10 pts) unlocked.'
              : 'Good effort! Review the explanations below to strengthen any missed concepts.'}
          </p>
          {result.newlyEarnedBadges && result.newlyEarnedBadges.length > 0 && (
            <div className="new-badges-box">
              <strong>New Badge(s) Unlocked!</strong>
              <div className="lesson-meta" style={{ marginTop: '0.45rem', marginBottom: 0 }}>
                {result.newlyEarnedBadges.map((b) => (
                  <span key={b.id} className="pill pill-up">
                    ★ {b.name}
                  </span>
                ))}
              </div>
            </div>
          )}
        </div>

        <div className="feedback-list">
          {result.results.map((item, idx) => (
            <div
              key={item.questionId}
              className={`feedback-item ${item.correct ? 'feedback-correct' : 'feedback-wrong'}`}
            >
              <div className="card-header">
                <strong>Question {idx + 1}</strong>
                <span className={`pill ${item.correct ? 'pill-up' : 'pill-down'}`}>
                  {item.correct ? 'Correct' : 'Incorrect'}
                </span>
              </div>
              <p className="feedback-question">{item.questionText}</p>
              <p className="stat-meta">
                Your answer: <strong>{item.selectedOption}</strong>
                {!item.correct && (
                  <>
                    {' '}• Correct answer: <strong>{item.correctOption}</strong>
                  </>
                )}
              </p>
              {item.explanation && <p className="feedback-explanation">{item.explanation}</p>}
            </div>
          ))}
        </div>
      </section>
    );
  }

  const answeredCount = Object.keys(selected).length;
  const totalCount = quiz.questions.length;

  return (
    <section className="card">
      <div className="card-header">
        <button type="button" className="btn btn-outline" onClick={onBack}>
          &larr; Back to Lesson
        </button>
        <span className="pill pill-neutral">
          Answered {answeredCount} / {totalCount}
        </span>
      </div>

      <div className="lesson-meta">
        <span className="badge">{quiz.subjectName}</span>
        <span className="pill pill-neutral">Class {quiz.grade}</span>
        <span className="pill pill-neutral">{quiz.topic}</span>
      </div>
      <h2 className="lesson-title">Quiz: {quiz.lessonTitle}</h2>

      <form onSubmit={handleSubmit} className="quiz-form">
        {quiz.questions.map((question, idx) => (
          <fieldset key={question.id} className="question-block">
            <legend className="question-legend">
              {idx + 1}. {question.questionText}
            </legend>
            <div style={{ marginTop: '0.35rem' }}>
              <SpeakButton
                text={`Question ${idx + 1}. ${question.questionText}. Option A: ${question.optionA}. Option B: ${question.optionB}. Option C: ${question.optionC}. Option D: ${question.optionD}.`}
                language="en"
                label="Read Question"
                compact
              />
            </div>
            <div className="options-list">
              {OPTION_KEYS.map(({ key, field }) => {
                const checked = selected[question.id] === key;
                return (
                  <label
                    key={key}
                    className={`option-item ${checked ? 'option-item-selected' : ''}`}
                  >
                    <input
                      type="radio"
                      name={`question-${question.id}`}
                      value={key}
                      checked={checked}
                      onChange={() => handleSelect(question.id, key)}
                    />
                    <span className="option-key">{key}.</span>
                    <span>{question[field]}</span>
                  </label>
                );
              })}
            </div>
          </fieldset>
        ))}

        {error && <div className="error-box">{error}</div>}

        <button
          type="submit"
          className="btn btn-full"
          disabled={submitting || answeredCount < totalCount}
        >
          {submitting
            ? 'Checking & Saving Answers...'
            : answeredCount < totalCount
              ? `Answer all ${totalCount} questions to submit`
              : 'Submit Quiz'}
        </button>
      </form>
    </section>
  );
}
