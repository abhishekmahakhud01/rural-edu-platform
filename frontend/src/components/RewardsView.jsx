import { useCallback, useEffect, useState } from 'react';
import { fetchRewards } from '../api/client';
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

const RULE_LABELS = {
  QUIZZES_COMPLETED: (n) => `Complete ${n} quiz${n === 1 ? '' : 'zes'}`,
  PERFECT_QUIZZES: (n) => `Score 100% on ${n} quiz${n === 1 ? '' : 'zes'}`,
  TOTAL_POINTS: (n) => `Earn ${n} total points`,
  STREAK_DAYS: (n) => `Maintain a ${n}-day streak`,
};

export default function RewardsView({ token }) {
  const [rewards, setRewards] = useState(() => getCachedValue(token, 'rewards'));
  const [loading, setLoading] = useState(() => !getCachedValue(token, 'rewards'));
  const [error, setError] = useState('');

  const loadRewards = useCallback(async () => {
    setLoading(true);
    setError('');
    try {
      const data = await fetchRewards(token);
      setRewards(data);
      setCachedValue(token, 'rewards', data);
    } catch (err) {
      setError(err.message || 'Could not load rewards.');
    } finally {
      setLoading(false);
    }
  }, [token]);

  useEffect(() => {
    loadRewards();
  }, [loadRewards]);

  if (loading && !rewards) {
    return (
      <section className="card">
        <p className="subtitle">Loading your points, badges, and streaks...</p>
      </section>
    );
  }

  return (
    <section className="rewards-section">
      <section className="card">
        <div className="card-header">
          <div>
            <h2 className="card-title">Points, Badges &amp; Learning Streaks</h2>
            <p className="stat-meta">
              Earn 10 pts per right answer, +5 completion bonus, and +10 for a 100% score.
            </p>
          </div>
          <button type="button" className="btn btn-outline" onClick={loadRewards} disabled={loading}>
            {loading ? 'Refreshing...' : 'Refresh'}
          </button>
        </div>

        {rewards && (
          <div className="stats-grid">
            <div className="stat-card">
              <span className="stat-label">Total Points</span>
              <strong className="stat-value">{rewards.totalPoints}</strong>
            </div>
            <div className="stat-card">
              <span className="stat-label">Current Streak</span>
              <strong className="stat-value">{rewards.currentStreak} day(s)</strong>
              <span className="stat-meta">Best: {rewards.longestStreak} day(s)</span>
            </div>
            <div className="stat-card">
              <span className="stat-label">Badges Unlocked</span>
              <strong className="stat-value">
                {rewards.badgesEarnedCount} / {rewards.totalBadgesCount}
              </strong>
            </div>
          </div>
        )}
      </section>

      {error && <div className="error-box">{error}</div>}

      {rewards && (
        <>
          <section className="card">
            <div className="card-header">
              <h3 className="card-title">Achievement Badges</h3>
            </div>
            <div className="badge-grid">
              {rewards.badges.map((badge) => {
                const ruleFormatter = RULE_LABELS[badge.ruleType];
                const criteria = ruleFormatter ? ruleFormatter(badge.threshold) : '';
                return (
                  <article
                    key={badge.id}
                    className={`badge-card ${badge.earned ? 'badge-card-earned' : 'badge-card-locked'}`}
                  >
                    <div className="card-header">
                      <strong>{badge.name}</strong>
                      <span className={`pill ${badge.earned ? 'pill-up' : 'pill-neutral'}`}>
                        {badge.earned ? 'Earned' : 'Locked'}
                      </span>
                    </div>
                    <p className="lesson-card-summary" style={{ marginBottom: '0.4rem' }}>
                      {badge.description}
                    </p>
                    <div className="stat-meta">
                      {badge.earned
                        ? `Unlocked ${formatDateTime(badge.earnedAt)}`
                        : `Goal: ${criteria}`}
                    </div>
                  </article>
                );
              })}
            </div>
          </section>

          <section className="card">
            <div className="card-header">
              <h3 className="card-title">Points History</h3>
            </div>
            {rewards.pointsHistory.length === 0 ? (
              <p className="subtitle">
                No points earned yet. Complete a quiz to earn your first points!
              </p>
            ) : (
              <div className="attempt-list">
                {rewards.pointsHistory.map((item) => (
                  <div key={item.id} className="status-row">
                    <div>
                      <strong>{item.reason}</strong>
                      <div className="stat-meta">{formatDateTime(item.createdAt)}</div>
                    </div>
                    <span className="pill pill-up">+{item.pointsDelta} pts</span>
                  </div>
                ))}
              </div>
            )}
          </section>
        </>
      )}
    </section>
  );
}
