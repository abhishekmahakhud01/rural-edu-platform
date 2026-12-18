import { useCallback, useEffect, useState } from 'react';
import {
  fetchDashboard,
  updatePreferredLanguage,
} from './api/client';
import AiPracticeView from './components/AiPracticeView';
import AiTutorView from './components/AiTutorView';
import AuthPage from './components/AuthPage';
import LeaderboardView from './components/LeaderboardView';
import LessonsBrowser from './components/LessonsBrowser';
import ProgressHistory from './components/ProgressHistory';
import RewardsView from './components/RewardsView';
import StudentDashboard from './components/StudentDashboard';
import TeacherDashboard from './components/TeacherDashboard';
import TopicInsightsView from './components/TopicInsightsView';
import { LANGUAGES, t } from './i18n/translations';
import { clearTabCache } from './utils/tabCache';

const TOKEN_STORAGE_KEY = 'rural_edu_token';
const LANG_STORAGE_KEY = 'rural_edu_lang';

function App() {
  const [token, setToken] = useState(() => localStorage.getItem(TOKEN_STORAGE_KEY) || '');
  const [language, setLanguage] = useState(() => localStorage.getItem(LANG_STORAGE_KEY) || 'en');
  const [dashboard, setDashboard] = useState(null);
  const [dashboardLoading, setDashboardLoading] = useState(Boolean(localStorage.getItem(TOKEN_STORAGE_KEY)));
  const [dashboardError, setDashboardError] = useState('');
  const [activeTab, setActiveTab] = useState('dashboard');
  const [lessonSubjectFilter, setLessonSubjectFilter] = useState(null);
  const [lessonInitialId, setLessonInitialId] = useState(null);
  const [tutorInitialTopic, setTutorInitialTopic] = useState('');
  const [practiceInitialTopic, setPracticeInitialTopic] = useState('');

  const loadDashboard = useCallback(async (activeToken) => {
    if (!activeToken) {
      setDashboard(null);
      setDashboardLoading(false);
      return;
    }
    setDashboardLoading(true);
    setDashboardError('');
    try {
      const data = await fetchDashboard(activeToken);
      setDashboard(data);
      if (data?.student?.role === 'TEACHER') {
        setActiveTab((prev) => (prev === 'dashboard' ? 'teacher' : prev));
      }
      if (data?.student?.preferredLanguage) {
        setLanguage(data.student.preferredLanguage);
        localStorage.setItem(LANG_STORAGE_KEY, data.student.preferredLanguage);
      }
    } catch (err) {
      if (err.status === 401) {
        localStorage.removeItem(TOKEN_STORAGE_KEY);
        setToken('');
        setDashboard(null);
      } else {
        setDashboardError(err.message || 'Could not load dashboard.');
      }
    } finally {
      setDashboardLoading(false);
    }
  }, []);

  useEffect(() => {
    loadDashboard(token);
  }, [token, loadDashboard]);

  async function handleLanguageChange(nextLang) {
    setLanguage(nextLang);
    localStorage.setItem(LANG_STORAGE_KEY, nextLang);
    if (token) {
      try {
        await updatePreferredLanguage(token, nextLang);
      } catch {
        // Keep local language selection even if offline
      }
    }
  }

  function handleAuthenticated(authResponse) {
    localStorage.setItem(TOKEN_STORAGE_KEY, authResponse.token);
    if (authResponse.student?.preferredLanguage) {
      setLanguage(authResponse.student.preferredLanguage);
      localStorage.setItem(LANG_STORAGE_KEY, authResponse.student.preferredLanguage);
    }
    setToken(authResponse.token);
    setActiveTab(authResponse.student?.role === 'TEACHER' ? 'teacher' : 'dashboard');
  }

  function handleLogout() {
    localStorage.removeItem(TOKEN_STORAGE_KEY);
    clearTabCache();
    setToken('');
    setDashboard(null);
    setDashboardError('');
    setActiveTab('dashboard');
    setLessonSubjectFilter(null);
    setLessonInitialId(null);
    setTutorInitialTopic('');
    setPracticeInitialTopic('');
  }

  function handleOpenLessons(subjectId = null) {
    setLessonInitialId(null);
    setLessonSubjectFilter(subjectId);
    setActiveTab('lessons');
  }

  function handleReviseLesson(lessonId) {
    setLessonSubjectFilter(null);
    setLessonInitialId(lessonId);
    setActiveTab('lessons');
  }

  function handleAskTutor(topicName = '') {
    setTutorInitialTopic(topicName);
    setActiveTab('tutor');
  }

  function handleStartPractice(topicName = '') {
    setPracticeInitialTopic(topicName);
    setActiveTab('practice');
  }

  const isTeacher = dashboard?.student?.role === 'TEACHER';

  return (
    <main className="page">
      <header className="header header-row">
        <div>
          <span className="badge">{t(language, 'appBadge')}</span>
          <h1>{t(language, 'appTitle')}</h1>
          <p className="subtitle">{t(language, 'appSubtitle')}</p>
        </div>
        <div className="header-actions">
          <div className="grade-picker">
            <label htmlFor="header-language-select" className="stat-label">
              {t(language, 'languageLabel')}
            </label>
            <select
              id="header-language-select"
              value={language}
              onChange={(e) => handleLanguageChange(e.target.value)}
            >
              {LANGUAGES.map((lang) => (
                <option key={lang.code} value={lang.code}>
                  {lang.label}
                </option>
              ))}
            </select>
          </div>
          {token && (
            <button type="button" className="btn btn-outline" onClick={handleLogout}>
              {t(language, 'logOut')}
            </button>
          )}
        </div>
      </header>

      {token && (
        <nav className="nav-tabs" aria-label="Main Navigation">
          {isTeacher ? (
            <button
              type="button"
              className={`nav-tab ${activeTab === 'teacher' ? 'nav-tab-active' : ''}`}
              onClick={() => setActiveTab('teacher')}
            >
              {t(language, 'navTeacher')}
            </button>
          ) : (
            <button
              type="button"
              className={`nav-tab ${activeTab === 'dashboard' ? 'nav-tab-active' : ''}`}
              onClick={() => setActiveTab('dashboard')}
            >
              {t(language, 'navDashboard')}
            </button>
          )}
          <button
            type="button"
            className={`nav-tab ${activeTab === 'lessons' ? 'nav-tab-active' : ''}`}
            onClick={() => handleOpenLessons(null)}
          >
            {t(language, 'navLessons')}
          </button>
          {!isTeacher && (
            <>
              <button
                type="button"
                className={`nav-tab ${activeTab === 'history' ? 'nav-tab-active' : ''}`}
                onClick={() => setActiveTab('history')}
              >
                {t(language, 'navHistory')}
              </button>
              <button
                type="button"
                className={`nav-tab ${activeTab === 'rewards' ? 'nav-tab-active' : ''}`}
                onClick={() => setActiveTab('rewards')}
              >
                {t(language, 'navRewards')}
              </button>
            </>
          )}
          <button
            type="button"
            className={`nav-tab ${activeTab === 'leaderboard' ? 'nav-tab-active' : ''}`}
            onClick={() => setActiveTab('leaderboard')}
          >
            {t(language, 'navLeaderboard')}
          </button>
          {!isTeacher && (
            <button
              type="button"
              className={`nav-tab ${activeTab === 'insights' ? 'nav-tab-active' : ''}`}
              onClick={() => setActiveTab('insights')}
            >
              {t(language, 'navInsights')}
            </button>
          )}
          <button
            type="button"
            className={`nav-tab ${activeTab === 'tutor' ? 'nav-tab-active' : ''}`}
            onClick={() => handleAskTutor('')}
          >
            {t(language, 'navTutor')}
          </button>
          <button
            type="button"
            className={`nav-tab ${activeTab === 'practice' ? 'nav-tab-active' : ''}`}
            onClick={() => handleStartPractice('')}
          >
            {t(language, 'navPractice')}
          </button>
        </nav>
      )}

      {token ? (
        <div key={activeTab} className="tab-panel-enter">
          {activeTab === 'teacher' && isTeacher ? (
            <TeacherDashboard
              token={token}
              onContentChanged={() => loadDashboard(token)}
            />
          ) : activeTab === 'lessons' ? (
            <LessonsBrowser
              token={token}
              defaultGrade={dashboard?.student?.grade || 6}
              initialSubjectId={lessonSubjectFilter}
              initialLessonId={lessonInitialId}
              language={language}
              onQuizCompleted={() => loadDashboard(token)}
            />
          ) : activeTab === 'history' ? (
            <ProgressHistory token={token} />
          ) : activeTab === 'rewards' ? (
            <RewardsView token={token} />
          ) : activeTab === 'leaderboard' ? (
            <LeaderboardView token={token} studentGrade={dashboard?.student?.grade || null} />
          ) : activeTab === 'insights' ? (
            <TopicInsightsView
              token={token}
              onReviseLesson={handleReviseLesson}
              onAskTutor={handleAskTutor}
            />
          ) : activeTab === 'tutor' ? (
            <AiTutorView
              token={token}
              initialTopic={tutorInitialTopic}
              language={language}
              onReviseLesson={handleReviseLesson}
              onStartPractice={handleStartPractice}
            />
          ) : activeTab === 'practice' ? (
            <AiPracticeView
              token={token}
              initialTopic={practiceInitialTopic}
              language={language}
              onPracticeCompleted={() => loadDashboard(token)}
            />
          ) : (
            <StudentDashboard
              dashboard={dashboard}
              loading={dashboardLoading}
              error={dashboardError}
              language={language}
              onRefresh={() => loadDashboard(token)}
              onOpenLessons={handleOpenLessons}
            />
          )}
        </div>
      ) : (
        <AuthPage
          onAuthenticated={handleAuthenticated}
          language={language}
          onLanguageChange={handleLanguageChange}
        />
      )}
    </main>
  );
}

export default App;
