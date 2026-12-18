import { useState } from 'react';
import { loginStudent, registerStudent } from '../api/client';
import { LANGUAGES, t } from '../i18n/translations';

const GRADES = [5, 6, 7, 8, 9, 10];

export default function AuthPage({ onAuthenticated, language = 'en', onLanguageChange }) {
  const [mode, setMode] = useState('login');
  const [fullName, setFullName] = useState('');
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [grade, setGrade] = useState(6);
  const [role, setRole] = useState('STUDENT');
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState('');
  const [fieldErrors, setFieldErrors] = useState({});

  function switchAuthView(nextMode, nextRole = role) {
    setMode(nextMode);
    setRole(nextRole);
    setError('');
    setFieldErrors({});
  }

  async function handleSubmit(event) {
    event.preventDefault();
    setError('');
    setFieldErrors({});
    setLoading(true);

    try {
      const auth =
        mode === 'register'
          ? await registerStudent({
              fullName,
              email,
              password,
              grade: Number(grade),
              preferredLanguage: language,
              role,
            })
          : await loginStudent({ email, password });

      if (mode === 'login') {
        const actualRole = auth.student?.role === 'TEACHER' ? 'TEACHER' : 'STUDENT';
        if (actualRole !== role) {
          setError(
            role === 'TEACHER'
              ? 'This account is registered as a Student. Please use Student Login.'
              : 'This account is registered as a Teacher. Please use Teacher Login.'
          );
          return;
        }
      }

      onAuthenticated(auth);
    } catch (err) {
      setError(err.message || 'Authentication failed.');
      setFieldErrors(err.fieldErrors || {});
    } finally {
      setLoading(false);
    }
  }

  return (
    <section className="card auth-card">
      <div className="tabs" role="tablist" aria-label="Authentication">
        <button
          type="button"
          role="tab"
          aria-selected={mode === 'login' && role === 'STUDENT'}
          className={`tab ${mode === 'login' && role === 'STUDENT' ? 'tab-active' : ''}`}
          onClick={() => switchAuthView('login', 'STUDENT')}
        >
          {t(language, 'loginTab')}
        </button>
        <button
          type="button"
          role="tab"
          aria-selected={mode === 'login' && role === 'TEACHER'}
          className={`tab ${mode === 'login' && role === 'TEACHER' ? 'tab-active' : ''}`}
          onClick={() => switchAuthView('login', 'TEACHER')}
        >
          {t(language, 'teacherLoginTab')}
        </button>
        <button
          type="button"
          role="tab"
          aria-selected={mode === 'register'}
          className={`tab ${mode === 'register' ? 'tab-active' : ''}`}
          onClick={() => switchAuthView('register', role)}
        >
          {t(language, 'registerTab')}
        </button>
      </div>

      <form onSubmit={handleSubmit} className="form">
        {mode === 'register' && (
          <>
            <div className="field">
              <label htmlFor="fullName">Full Name</label>
              <input
                id="fullName"
                type="text"
                value={fullName}
                onChange={(e) => setFullName(e.target.value)}
                placeholder="e.g. Asha Devi"
                required
                autoComplete="name"
              />
              {fieldErrors.fullName && <span className="field-error">{fieldErrors.fullName}</span>}
            </div>

            <div className="field">
              <label htmlFor="accountRole">{t(language, 'accountRole')}</label>
              <select
                id="accountRole"
                value={role}
                onChange={(e) => setRole(e.target.value)}
              >
                <option value="STUDENT">{t(language, 'roleStudent')}</option>
                <option value="TEACHER">{t(language, 'roleTeacher')}</option>
              </select>
            </div>

            <div className="field">
              <label htmlFor="grade">
                {role === 'TEACHER' ? 'Primary Class Taught (5–10)' : 'Class (5–10)'}
              </label>
              <select
                id="grade"
                value={grade}
                onChange={(e) => setGrade(Number(e.target.value))}
              >
                {GRADES.map((g) => (
                  <option key={g} value={g}>
                    Class {g}
                  </option>
                ))}
              </select>
              {fieldErrors.grade && <span className="field-error">{fieldErrors.grade}</span>}
            </div>

            <div className="field">
              <label htmlFor="preferredLanguage">{t(language, 'preferredLanguage')}</label>
              <select
                id="preferredLanguage"
                value={language}
                onChange={(e) => onLanguageChange && onLanguageChange(e.target.value)}
              >
                {LANGUAGES.map((lang) => (
                  <option key={lang.code} value={lang.code}>
                    {lang.label}
                  </option>
                ))}
              </select>
            </div>
          </>
        )}

        <div className="field">
          <label htmlFor="email">Email Address</label>
          <input
            id="email"
            type="email"
            value={email}
            onChange={(e) => setEmail(e.target.value)}
            placeholder={role === 'TEACHER' ? 'teacher@example.com' : 'student@example.com'}
            required
            autoComplete="email"
          />
          {fieldErrors.email && <span className="field-error">{fieldErrors.email}</span>}
        </div>

        <div className="field">
          <label htmlFor="password">Password</label>
          <input
            id="password"
            type="password"
            value={password}
            onChange={(e) => setPassword(e.target.value)}
            placeholder={mode === 'register' ? 'At least 6 characters' : 'Enter your password'}
            required
            minLength={mode === 'register' ? 6 : 1}
            autoComplete={mode === 'register' ? 'new-password' : 'current-password'}
          />
          {fieldErrors.password && <span className="field-error">{fieldErrors.password}</span>}
        </div>

        {error && <div className="error-box">{error}</div>}

        <button type="submit" className="btn btn-full" disabled={loading}>
          {loading
            ? mode === 'register'
              ? 'Creating account...'
              : 'Signing in...'
            : mode === 'register'
              ? role === 'TEACHER'
                ? 'Register as Teacher'
                : 'Register & Start Learning'
              : role === 'TEACHER'
                ? 'Log In as Teacher'
                : 'Log In as Student'}
        </button>
      </form>
    </section>
  );
}
