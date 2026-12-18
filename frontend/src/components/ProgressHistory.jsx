import { useCallback, useEffect, useState } from 'react';
import { fetchAttemptDetail, fetchLearningHistory } from '../api/client';
import { getCachedValue, setCachedValue } from '../utils/tabCache';

function formatDateTime(isoString) {
  if (!isoString) {
    return '';
  }
  return new Date(isoString).toLocaleString(undefined, {
    dateStyle: 'medium',
    timeStyle: 'short',
  });
}

export default function ProgressHistory({ token }) {
  const [history, setHistory] = useState(() => getCachedValue(token, 'history'));
  const [selectedAttempt, setSelectedAttempt] = useState(null);
  const [loading, setLoading] = useState(() => !getCachedValue(token, 'history'));
  const [detailLoading, setDetailLoading] = useState(false);
  const [error, setError] = useState('');

  const loadHistory = useCallback(async () => {
    setLoading(true);
    setError('');
    try {
      const data = await fetchLearningHistory(token);
      setHistory(data);
      setCachedValue(token, 'history', data);
    } catch (err) {
      setError(err.message || 'Could not load learning history.');
    } finally {
      setLoading(false);
    }
  }, [token]);

  useEffect(() => {
    loadHistory();
  }, [loadHistory]);

  async function handleReviewAttempt(attemptId) {
    setDetailLoading(true);
    setError('');
    try {
      const detail = await fetchAttemptDetail(token, attemptId);
      setSelectedAttempt(detail);
    } catch (err) {
      setError(err.message || 'Could not load saved answers.');
    } finally {
      setDetailLoading(false);
    }
  }

  if (selectedAttempt) {
    return (
      <section className="card">
        <div className="card-header">
          <button
            type="button"
            className="btn btn-outline"
            onClick={() => setSelectedAttempt(null)}
          >
            &larr; Back to Learning History
          </button>
          <span className="stat-meta">{formatDateTime(selectedAttempt.completedAt)}</span>
        </div>

        <div className="result-banner">
          <span className="badge">
            {selectedAttempt.subjectName} • {selectedAttempt.topic}
          </span>
          <h2 className="result-score">
            {selectedAttempt.lessonTitle}: {selectedAttempt.score} / {selectedAttempt.totalQuestions} (
            {selectedAttempt.scorePercent}%)
          </h2>
          <p className="subtitle">Saved answers from PostgreSQL</p>
        </div>

        <div className="feedback-list">
          {selectedAttempt.results.map((item, idx) => (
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
                Your saved answer: <strong>{item.selectedOption}</strong>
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

  return (
    <section className="history-section">
      <section className="card">
        <div className="card-header">
          <div>
            <h2 className="card-title">Saved Learning History</h2>
            <p className="stat-meta">All quiz attempts and selected answers saved to your account.</p>
          </div>
          <button type="button" className="btn btn-outline" onClick={loadHistory} disabled={loading}>
            {loading ? 'Loading...' : 'Refresh'}
          </button>
        </div>

        {history && (
          <div className="stats-grid">
            <div className="stat-card">
              <span className="stat-label">Quizzes Completed</span>
              <strong className="stat-value">{history.totalAttempts}</strong>
            </div>
            <div className="stat-card">
              <span className="stat-label">Lessons Completed</span>
              <strong className="stat-value">{history.completedLessonsCount}</strong>
            </div>
            <div className="stat-card">
              <span className="stat-label">Average Score</span>
              <strong className="stat-value">{history.averageScorePercent}%</strong>
            </div>
          </div>
        )}
      </section>

      {error && <div className="error-box">{error}</div>}

      {loading && !history ? (
        <section className="card">
          <p className="subtitle">Loading your saved progress...</p>
        </section>
      ) : !history || history.attempts.length === 0 ? (
        <section className="card">
          <p className="subtitle">
            No saved quiz attempts yet. Complete any lesson quiz to save your learning history.
          </p>
        </section>
      ) : (
        <section className="card">
          <div className="attempt-list">
            {history.attempts.map((attempt) => (
              <div key={attempt.attemptId} className="history-row">
                <div>
                  <div className="lesson-meta">
                    <span className="badge">{attempt.subjectName}</span>
                    <span className="pill pill-neutral">Class {attempt.grade}</span>
                  </div>
                  <strong>{attempt.lessonTitle}</strong>
                  <div className="stat-meta">
                    Topic: {attempt.topic} • {formatDateTime(attempt.completedAt)}
                  </div>
                </div>
                <div className="history-actions">
                  <div className="attempt-score">
                    <strong>
                      {attempt.score}/{attempt.totalQuestions} ({attempt.scorePercent}%)
                    </strong>
                    {attempt.pointsEarned > 0 && (
                      <div className="stat-meta">+{attempt.pointsEarned} pts</div>
                    )}
                  </div>
                  <button
                    type="button"
                    className="btn btn-outline"
                    disabled={detailLoading}
                    onClick={() => handleReviewAttempt(attempt.attemptId)}
                  >
                    Review Answers
                  </button>
                </div>
              </div>
            ))}
          </div>
        </section>
      )}
    </section>
  );
}
