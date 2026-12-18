import { useCallback, useEffect, useState } from 'react';
import { fetchTopicAnalysis } from '../api/client';
import { getCachedValue, setCachedValue } from '../utils/tabCache';

const STATUS_META = {
  WEAK: { label: 'Weak Topic (<60%)', pillClass: 'pill-down', barClass: 'bar-weak' },
  NEEDS_PRACTICE: { label: 'Needs Practice (60-79%)', pillClass: 'pill-loading', barClass: 'bar-mid' },
  STRONG: { label: 'Strong Topic (80%+)', pillClass: 'pill-up', barClass: 'bar-strong' },
};

export default function TopicInsightsView({ token, onReviseLesson, onAskTutor }) {
  const [analysis, setAnalysis] = useState(() => getCachedValue(token, 'insights'));
  const [loading, setLoading] = useState(() => !getCachedValue(token, 'insights'));
  const [error, setError] = useState('');

  const loadAnalysis = useCallback(async () => {
    setLoading(true);
    setError('');
    try {
      const data = await fetchTopicAnalysis(token);
      setAnalysis(data);
      setCachedValue(token, 'insights', data);
    } catch (err) {
      setError(err.message || 'Could not analyze topics.');
    } finally {
      setLoading(false);
    }
  }, [token]);

  useEffect(() => {
    loadAnalysis();
  }, [loadAnalysis]);

  if (loading && !analysis) {
    return (
      <section className="card">
        <p className="subtitle">Analyzing your quiz answers across topics...</p>
      </section>
    );
  }

  return (
    <section className="insights-section">
      <section className="card">
        <div className="card-header">
          <div>
            <h2 className="card-title">Topic Performance &amp; Weak Areas</h2>
            <p className="stat-meta">
              Calculated from all your saved quiz answers in PostgreSQL.
            </p>
          </div>
          <button type="button" className="btn btn-outline" onClick={loadAnalysis} disabled={loading}>
            {loading ? 'Analyzing...' : 'Refresh'}
          </button>
        </div>

        {analysis && (
          <div className="stats-grid">
            <div className="stat-card">
              <span className="stat-label">Overall Accuracy</span>
              <strong className="stat-value">{analysis.overallAccuracyPercent}%</strong>
              <span className="stat-meta">{analysis.totalAnswersAnalyzed} answer(s) analyzed</span>
            </div>
            <div className="stat-card">
              <span className="stat-label">Weak Topics</span>
              <strong className="stat-value" style={{ color: '#b91c1c' }}>
                {analysis.weakTopicsCount}
              </strong>
              <span className="stat-meta">Below 60% accuracy</span>
            </div>
            <div className="stat-card">
              <span className="stat-label">Needs Practice</span>
              <strong className="stat-value" style={{ color: '#a16207' }}>
                {analysis.needsPracticeCount}
              </strong>
              <span className="stat-meta">60% – 79% accuracy</span>
            </div>
            <div className="stat-card">
              <span className="stat-label">Strong Topics</span>
              <strong className="stat-value" style={{ color: '#15803d' }}>
                {analysis.strongTopicsCount}
              </strong>
              <span className="stat-meta">80% or higher</span>
            </div>
          </div>
        )}
      </section>

      {error && <div className="error-box">{error}</div>}

      {analysis && analysis.totalAnswersAnalyzed === 0 ? (
        <section className="card">
          <p className="subtitle">
            Complete at least one quiz so the platform can identify your strong and weak topics.
          </p>
        </section>
      ) : analysis && (
        <>
          <section className="card">
            <div className="card-header">
              <h3 className="card-title">Weak Topics to Focus On</h3>
              <span className="pill pill-down">{analysis.weakTopics.length} found</span>
            </div>
            {analysis.weakTopics.length === 0 ? (
              <p className="subtitle">
                Great job! No topics are currently below 60% accuracy.
              </p>
            ) : (
              <div className="topic-list">
                {analysis.weakTopics.map((topic) => (
                  <div key={`${topic.subjectName}-${topic.topic}`} className="topic-card topic-card-weak">
                    <div className="card-header">
                      <div>
                        <span className="badge">{topic.subjectName}</span>
                        <strong style={{ marginLeft: '0.5rem' }}>{topic.topic}</strong>
                      </div>
                      <span className="pill pill-down">{topic.accuracyPercent}% accuracy</span>
                    </div>
                    <div className="history-row" style={{ padding: '0.4rem 0 0', borderBottom: 'none' }}>
                      <span className="stat-meta">
                        {topic.correctCount}/{topic.totalAnswered} correct • Lesson: {topic.lessonTitle}
                      </span>
                      <div className="banner-actions">
                        {onAskTutor && (
                          <button
                            type="button"
                            className="btn"
                            onClick={() => onAskTutor(topic.topic)}
                          >
                            Ask AI Tutor
                          </button>
                        )}
                        {onReviseLesson && (
                          <button
                            type="button"
                            className="btn btn-outline"
                            onClick={() => onReviseLesson(topic.lessonId)}
                          >
                            Revise Lesson
                          </button>
                        )}
                      </div>
                    </div>
                  </div>
                ))}
              </div>
            )}
          </section>

          <section className="card">
            <div className="card-header">
              <h3 className="card-title">All Topics Breakdown</h3>
            </div>
            <div className="topic-list">
              {analysis.topics.map((topic) => {
                const meta = STATUS_META[topic.status] || STATUS_META.NEEDS_PRACTICE;
                return (
                  <div key={`${topic.subjectName}-${topic.topic}`} className="topic-row">
                    <div className="card-header" style={{ marginBottom: '0.35rem' }}>
                      <div>
                        <strong>{topic.topic}</strong>{' '}
                        <span className="stat-meta">({topic.subjectName})</span>
                      </div>
                      <span className={`pill ${meta.pillClass}`}>
                        {topic.accuracyPercent}% • {meta.label}
                      </span>
                    </div>
                    <div className="progress-track" style={{ marginBottom: '0.3rem' }}>
                      <div
                        className={`progress-fill ${meta.barClass}`}
                        style={{ width: `${topic.accuracyPercent}%` }}
                      />
                    </div>
                    <div className="stat-meta">
                      {topic.correctCount} correct, {topic.incorrectCount} incorrect out of{' '}
                      {topic.totalAnswered} answered
                    </div>
                  </div>
                );
              })}
            </div>
          </section>

          {analysis.recentMistakes.length > 0 && (
            <section className="card">
              <div className="card-header">
                <h3 className="card-title">Recent Incorrect Answers</h3>
                <span className="stat-meta">Used by AI Tutor in Step 11</span>
              </div>
              <div className="feedback-list">
                {analysis.recentMistakes.map((mistake, index) => (
                  <div key={`${mistake.questionId}-${index}`} className="feedback-item feedback-wrong">
                    <div className="lesson-meta">
                      <span className="badge">{mistake.subjectName}</span>
                      <span className="pill pill-neutral">{mistake.topic}</span>
                    </div>
                    <p className="feedback-question">{mistake.questionText}</p>
                    <p className="stat-meta">
                      Your answer: <strong>{mistake.selectedOption}</strong> • Correct answer:{' '}
                      <strong>{mistake.correctOption}</strong>
                    </p>
                    {mistake.explanation && (
                      <p className="feedback-explanation">{mistake.explanation}</p>
                    )}
                  </div>
                ))}
              </div>
            </section>
          )}
        </>
      )}
    </section>
  );
}
