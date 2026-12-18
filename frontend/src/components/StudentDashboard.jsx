import { t } from '../i18n/translations';

export default function StudentDashboard({
  dashboard,
  loading,
  error,
  onRefresh,
  onOpenLessons,
  language = 'en',
}) {
  if (loading && !dashboard) {
    return (
      <section className="card">
        <p className="subtitle">Loading your personalized dashboard...</p>
      </section>
    );
  }

  if (error && !dashboard) {
    return (
      <section className="card">
        <div className="error-box">{error}</div>
        <button type="button" className="btn" onClick={onRefresh}>
          Retry
        </button>
      </section>
    );
  }

  if (!dashboard) {
    return null;
  }

  const {
    student,
    totalLessonsInGrade,
    completedLessonsCount,
    completionPercent,
    quizzesTaken,
    averageScorePercent,
    badgesEarnedCount,
    subjectProgress,
    recentAttempts,
  } = dashboard;

  return (
    <div className="dashboard">
      <section className="card profile-banner">
        <div>
          <span className="pill pill-up">Class {student.grade}</span>
          <h2 className="banner-name">{t(language, 'welcome')}, {student.fullName}</h2>
          <p className="subtitle">{student.email}</p>
        </div>
        <div className="banner-actions">
          <button
            type="button"
            className="btn"
            onClick={() => onOpenLessons(null)}
          >
            {t(language, 'browseLessons')}
          </button>
          <button type="button" className="btn btn-outline" onClick={onRefresh} disabled={loading}>
            {loading ? '...' : t(language, 'refresh')}
          </button>
        </div>
      </section>

      {error && <div className="error-box">{error}</div>}

      <section className="stats-grid" aria-label="Student Progress Summary">
        <div className="stat-card">
          <span className="stat-label">{t(language, 'totalPoints')}</span>
          <strong className="stat-value">{student.totalPoints}</strong>
          <span className="stat-meta">{badgesEarnedCount} badge(s) earned</span>
        </div>

        <div className="stat-card">
          <span className="stat-label">{t(language, 'completedLessons')}</span>
          <strong className="stat-value">
            {completedLessonsCount} / {totalLessonsInGrade}
          </strong>
          <span className="stat-meta">{completionPercent}% of Class {student.grade}</span>
        </div>

        <div className="stat-card">
          <span className="stat-label">{t(language, 'quizProgress')}</span>
          <strong className="stat-value">{quizzesTaken}</strong>
          <span className="stat-meta">{averageScorePercent}% average score</span>
        </div>

        <div className="stat-card">
          <span className="stat-label">{t(language, 'learningStreak')}</span>
          <strong className="stat-value">{student.currentStreak} day(s)</strong>
          <span className="stat-meta">Best: {student.longestStreak} day(s)</span>
        </div>
      </section>

      <section className="card">
        <div className="card-header">
          <h3 className="card-title">Class {student.grade} Lesson Progress</h3>
          <span className="stat-meta">{completionPercent}% complete</span>
        </div>
        <div className="progress-track" role="progressbar" aria-valuenow={completionPercent} aria-valuemin={0} aria-valuemax={100}>
          <div className="progress-fill" style={{ width: `${completionPercent}%` }} />
        </div>

        {subjectProgress.length === 0 ? (
          <p className="hint">
            No subjects available yet.
          </p>
        ) : (
          <div className="subject-list">
            {subjectProgress.map((subject) => (
              <div key={subject.subjectId} className="status-row">
                <button
                  type="button"
                  className="link-btn"
                  onClick={() => onOpenLessons(subject.subjectId)}
                >
                  {subject.subjectName} &rarr;
                </button>
                <strong>
                  {subject.completedLessons} / {subject.totalLessons} lessons
                </strong>
              </div>
            ))}
          </div>
        )}
      </section>

      <section className="card">
        <div className="card-header">
          <h3 className="card-title">Recent Quiz Activity</h3>
        </div>
        {recentAttempts.length === 0 ? (
          <p className="subtitle">
            No quizzes completed yet. Your quiz scores and earned points will appear here once you take a quiz.
          </p>
        ) : (
          <div className="attempt-list">
            {recentAttempts.map((attempt) => (
              <div key={attempt.attemptId} className="status-row">
                <div>
                  <strong>{attempt.lessonTitle}</strong>
                  <div className="stat-meta">
                    {attempt.subjectName} • {attempt.topic}
                  </div>
                </div>
                <div className="attempt-score">
                  <strong>
                    {attempt.score}/{attempt.totalQuestions}
                  </strong>
                  <div className="stat-meta">+{attempt.pointsEarned} pts</div>
                </div>
              </div>
            ))}
          </div>
        )}
      </section>
    </div>
  );
}
