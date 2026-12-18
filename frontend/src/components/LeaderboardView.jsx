import { useCallback, useEffect, useState } from 'react';
import { fetchLeaderboard } from '../api/client';
import { getCachedValue, setCachedValue } from '../utils/tabCache';

const GRADES = [5, 6, 7, 8, 9, 10];

export default function LeaderboardView({ token, studentGrade }) {
  const [gradeFilter, setGradeFilter] = useState(null);
  const [board, setBoard] = useState(() => getCachedValue(token, 'leaderboard:all'));
  const [loading, setLoading] = useState(() => !getCachedValue(token, 'leaderboard:all'));
  const [error, setError] = useState('');

  const loadLeaderboard = useCallback(async () => {
    const cacheKey = `leaderboard:${gradeFilter ?? 'all'}`;
    const cached = getCachedValue(token, cacheKey);
    if (cached) {
      setBoard(cached);
    }
    setLoading(!cached);
    setError('');
    try {
      const data = await fetchLeaderboard(token, gradeFilter);
      setBoard(data);
      setCachedValue(token, cacheKey, data);
    } catch (err) {
      setError(err.message || 'Could not load leaderboard.');
    } finally {
      setLoading(false);
    }
  }, [token, gradeFilter]);

  useEffect(() => {
    loadLeaderboard();
  }, [loadLeaderboard]);

  return (
    <section className="leaderboard-section">
      <section className="card">
        <div className="card-header">
          <div>
            <h2 className="card-title">Student Leaderboard</h2>
            <p className="stat-meta">
              Compare total points, streaks, and badges across Classes 5–10.
            </p>
          </div>
          <button
            type="button"
            className="btn btn-outline"
            onClick={loadLeaderboard}
            disabled={loading}
          >
            {loading ? 'Refreshing...' : 'Refresh'}
          </button>
        </div>

        <div className="subject-pills" role="tablist" aria-label="Filter leaderboard by class">
          <button
            type="button"
            className={`pill-btn ${gradeFilter === null ? 'pill-btn-active' : ''}`}
            onClick={() => setGradeFilter(null)}
          >
            All Classes
          </button>
          {studentGrade && (
            <button
              type="button"
              className={`pill-btn ${gradeFilter === studentGrade ? 'pill-btn-active' : ''}`}
              onClick={() => setGradeFilter(studentGrade)}
            >
              My Class (Class {studentGrade})
            </button>
          )}
          {GRADES.filter((g) => g !== studentGrade).map((g) => (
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

      {board?.currentStudent && (
        <section className="card your-rank-card">
          <div className="card-header">
            <div>
              <span className="stat-label">
                Your Rank {gradeFilter ? `(Class ${gradeFilter})` : '(Overall)'}
              </span>
              <h3 className="banner-name" style={{ marginTop: '0.2rem' }}>
                #{board.currentStudent.rank} of {board.totalStudents} student(s)
              </h3>
            </div>
            <div className="attempt-score">
              <strong className="stat-value">{board.currentStudent.totalPoints} pts</strong>
              <div className="stat-meta">
                {board.currentStudent.badgesCount} badge(s) • {board.currentStudent.currentStreak}d streak
              </div>
            </div>
          </div>
        </section>
      )}

      {error && <div className="error-box">{error}</div>}

      {loading && !board ? (
        <section className="card">
          <p className="subtitle">Loading rankings...</p>
        </section>
      ) : !board || board.entries.length === 0 ? (
        <section className="card">
          <p className="subtitle">No students found in this class yet.</p>
        </section>
      ) : (
        <section className="card">
          <div className="leaderboard-list">
            {board.entries.map((entry) => {
              const rankClass =
                entry.rank === 1
                  ? 'rank-gold'
                  : entry.rank === 2
                    ? 'rank-silver'
                    : entry.rank === 3
                      ? 'rank-bronze'
                      : 'rank-normal';
              return (
                <div
                  key={entry.studentId}
                  className={`leaderboard-row ${entry.currentUser ? 'leaderboard-row-me' : ''}`}
                >
                  <div className="leaderboard-left">
                    <span className={`rank-badge ${rankClass}`}>#{entry.rank}</span>
                    <div>
                      <strong>
                        {entry.fullName}
                        {entry.currentUser && <span className="you-tag"> (You)</span>}
                      </strong>
                      <div className="stat-meta">
                        Class {entry.grade} • {entry.badgesCount} badge(s) • {entry.currentStreak}d streak
                      </div>
                    </div>
                  </div>
                  <div className="attempt-score">
                    <strong>{entry.totalPoints} pts</strong>
                  </div>
                </div>
              );
            })}
          </div>
        </section>
      )}
    </section>
  );
}
