const API_BASE_URL = import.meta.env.VITE_API_BASE_URL || 'http://localhost:8080';

export class ApiError extends Error {
  constructor(message, status, fieldErrors = {}) {
    super(message);
    this.status = status;
    this.fieldErrors = fieldErrors;
  }
}

async function requestJson(path, options = {}) {
  const { token, headers = {}, ...rest } = options;
  const response = await fetch(`${API_BASE_URL}${path}`, {
    ...rest,
    headers: {
      'Content-Type': 'application/json',
      ...(token ? { Authorization: `Bearer ${token}` } : {}),
      ...headers,
    },
  });

  const data = await response.json().catch(() => null);
  if (!response.ok) {
    throw new ApiError(
      data?.message || `Request failed (HTTP ${response.status})`,
      response.status,
      data?.errors || {}
    );
  }
  return data;
}

export async function fetchHealthStatus() {
  const response = await fetch(`${API_BASE_URL}/api/health`);
  const data = await response.json().catch(() => null);
  if (!response.ok && !data) {
    throw new Error(`HTTP ${response.status}`);
  }
  return { ok: response.ok, status: response.status, data };
}

export function registerStudent(payload) {
  return requestJson('/api/auth/register', {
    method: 'POST',
    body: JSON.stringify(payload),
  });
}

export function loginStudent(payload) {
  return requestJson('/api/auth/login', {
    method: 'POST',
    body: JSON.stringify(payload),
  });
}

export function fetchCurrentStudent(token) {
  return requestJson('/api/auth/me', {
    method: 'GET',
    token,
  });
}

export function updatePreferredLanguage(token, preferredLanguage) {
  return requestJson('/api/auth/language', {
    method: 'PATCH',
    token,
    body: JSON.stringify({ preferredLanguage }),
  });
}

export function fetchDashboard(token) {
  return requestJson('/api/dashboard', {
    method: 'GET',
    token,
  });
}

export function fetchSubjects(token) {
  return requestJson('/api/subjects', {
    method: 'GET',
    token,
  });
}

export function fetchLessons(token, { grade, subjectId } = {}) {
  const params = new URLSearchParams();
  if (grade != null) {
    params.set('grade', String(grade));
  }
  if (subjectId != null) {
    params.set('subjectId', String(subjectId));
  }
  const qs = params.toString();
  return requestJson(`/api/lessons${qs ? `?${qs}` : ''}`, {
    method: 'GET',
    token,
  });
}

export function fetchLessonDetail(token, lessonId) {
  return requestJson(`/api/lessons/${lessonId}`, {
    method: 'GET',
    token,
  });
}

export function fetchQuiz(token, lessonId) {
  return requestJson(`/api/lessons/${lessonId}/quiz`, {
    method: 'GET',
    token,
  });
}

export function submitQuiz(token, lessonId, answers) {
  return requestJson(`/api/lessons/${lessonId}/quiz/submit`, {
    method: 'POST',
    token,
    body: JSON.stringify({ answers }),
  });
}

export function fetchLearningHistory(token) {
  return requestJson('/api/progress', {
    method: 'GET',
    token,
  });
}

export function fetchAttemptDetail(token, attemptId) {
  return requestJson(`/api/progress/attempts/${attemptId}`, {
    method: 'GET',
    token,
  });
}

export function fetchRewards(token) {
  return requestJson('/api/rewards', {
    method: 'GET',
    token,
  });
}

export function fetchLeaderboard(token, grade = null) {
  const qs = grade != null ? `?grade=${grade}` : '';
  return requestJson(`/api/leaderboard${qs}`, {
    method: 'GET',
    token,
  });
}

export function fetchTopicAnalysis(token) {
  return requestJson('/api/analytics/topics', {
    method: 'GET',
    token,
  });
}

export function askAiTutor(token, payload) {
  return requestJson('/api/ai/tutor', {
    method: 'POST',
    token,
    body: JSON.stringify(payload),
  });
}

export function generateAiPractice(token, payload) {
  return requestJson('/api/ai/practice/generate', {
    method: 'POST',
    token,
    body: JSON.stringify(payload),
  });
}

export function submitAiPractice(token, sessionId, answers) {
  return requestJson(`/api/ai/practice/${sessionId}/submit`, {
    method: 'POST',
    token,
    body: JSON.stringify({ answers }),
  });
}

export function fetchTeacherDashboard(token, grade = null) {
  const qs = grade != null ? `?grade=${grade}` : '';
  return requestJson(`/api/teacher/dashboard${qs}`, {
    method: 'GET',
    token,
  });
}

export function fetchTeacherLessons(token, { grade, subjectId } = {}) {
  const params = new URLSearchParams();
  if (grade != null) {
    params.set('grade', String(grade));
  }
  if (subjectId != null) {
    params.set('subjectId', String(subjectId));
  }
  const qs = params.toString();
  return requestJson(`/api/teacher/lessons${qs ? `?${qs}` : ''}`, {
    method: 'GET',
    token,
  });
}

export function createTeacherLesson(token, payload) {
  return requestJson('/api/teacher/lessons', {
    method: 'POST',
    token,
    body: JSON.stringify(payload),
  });
}

export function addTeacherQuestion(token, lessonId, payload) {
  return requestJson(`/api/teacher/lessons/${lessonId}/questions`, {
    method: 'POST',
    token,
    body: JSON.stringify(payload),
  });
}

export { API_BASE_URL };
