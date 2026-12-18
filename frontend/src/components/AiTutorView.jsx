import { useEffect, useState } from 'react';
import { askAiTutor, fetchTopicAnalysis } from '../api/client';
import { getCachedValue, setCachedValue } from '../utils/tabCache';
import SpeakButton from './SpeakButton';
import VoiceInputButton from './VoiceInputButton';

export default function AiTutorView({
  token,
  initialTopic = '',
  language = 'en',
  onReviseLesson,
  onStartPractice,
}) {
  const [analysis, setAnalysis] = useState(() => getCachedValue(token, 'insights'));
  const [topic, setTopic] = useState(initialTopic);
  const [question, setQuestion] = useState('');
  const [response, setResponse] = useState(null);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState('');

  useEffect(() => {
    setTopic(initialTopic);
  }, [initialTopic]);

  useEffect(() => {
    let cancelled = false;
    fetchTopicAnalysis(token)
      .then((data) => {
        if (!cancelled) {
          setAnalysis(data);
          setCachedValue(token, 'insights', data);
          if (!initialTopic && data?.weakTopics?.length > 0) {
            setTopic((prev) => prev || data.weakTopics[0].topic);
          }
        }
      })
      .catch(() => {
        // Ignore if student has no quiz history yet; tutor still works with custom topic
      });
    return () => {
      cancelled = true;
    };
  }, [token, initialTopic]);

  async function handleAsk(event, overrideTopic = null) {
    if (event) {
      event.preventDefault();
    }
    const targetTopic = overrideTopic !== null ? overrideTopic : topic;
    setLoading(true);
    setError('');
    try {
      const data = await askAiTutor(token, {
        topic: targetTopic || null,
        question: question || null,
        language,
      });
      setResponse(data);
      if (data.focusTopic && !targetTopic) {
        setTopic(data.focusTopic);
      }
    } catch (err) {
      setError(err.message || 'Could not reach AI Tutor.');
    } finally {
      setLoading(false);
    }
  }

  return (
    <section className="tutor-section">
      <section className="card">
        <div className="card-header">
          <div>
            <h2 className="card-title">Gemini AI Personal Tutor</h2>
            <p className="stat-meta">
              Get simple step-by-step explanations based on your weak topics and missed quiz answers.
            </p>
          </div>
          <span className="badge">AI Tutor</span>
        </div>

        {analysis && analysis.weakTopics && analysis.weakTopics.length > 0 && (
          <div style={{ marginBottom: '0.9rem' }}>
            <div className="stat-label" style={{ marginBottom: '0.4rem' }}>
              Your Weak Topics (click to focus)
            </div>
            <div className="subject-pills">
              {analysis.weakTopics.map((wt) => (
                <button
                  key={`${wt.subjectName}-${wt.topic}`}
                  type="button"
                  className={`pill-btn ${topic === wt.topic ? 'pill-btn-active' : ''}`}
                  onClick={() => {
                    setTopic(wt.topic);
                    handleAsk(null, wt.topic);
                  }}
                >
                  {wt.topic} ({wt.accuracyPercent}%)
                </button>
              ))}
            </div>
          </div>
        )}

        <form onSubmit={(e) => handleAsk(e, null)} className="form">
          <div className="field">
            <div className="field-label-row">
              <label htmlFor="tutor-topic">Topic (leave blank to auto-pick your weakest topic)</label>
              <VoiceInputButton
                language={language}
                label="Speak Topic"
                onTranscript={(text) => setTopic(text)}
              />
            </div>
            <input
              id="tutor-topic"
              type="text"
              value={topic}
              onChange={(e) => setTopic(e.target.value)}
              placeholder="e.g. Fractions & Decimals, Force & Motion, Active and Passive Voice"
            />
          </div>

          <div className="field">
            <div className="field-label-row">
              <label htmlFor="tutor-question">Your Question (optional)</label>
              <VoiceInputButton
                language={language}
                label="Speak Question"
                onTranscript={(text) =>
                  setQuestion((prev) => (prev ? `${prev} ${text}` : text))
                }
              />
            </div>
            <textarea
              id="tutor-question"
              rows={3}
              value={question}
              onChange={(e) => setQuestion(e.target.value)}
              placeholder="e.g. Explain why I got this question wrong and show me an easy example."
            />
          </div>

          {error && <div className="error-box">{error}</div>}

          <button type="submit" className="btn btn-full" disabled={loading}>
            {loading ? 'Asking Gemini Tutor...' : 'Explain & Recommend Lessons'}
          </button>
        </form>
      </section>

      {response && (
        <section className="card tutor-response">
          <div className="card-header">
            <div className="lesson-meta" style={{ marginBottom: 0 }}>
              <span className="badge">{response.subjectName}</span>
              <span className="pill pill-neutral">{response.focusTopic}</span>
            </div>
            <div className="banner-actions">
              <span
                className={`pill ${response.poweredBy === 'GEMINI' ? 'pill-up' : 'pill-loading'}`}
              >
                {response.poweredBy === 'GEMINI' ? 'Powered by Gemini AI' : 'Offline Study Guide'}
              </span>
              {onStartPractice && (
                <button
                  type="button"
                  className="btn"
                  onClick={() => onStartPractice(response.focusTopic)}
                >
                  Practice This Topic with AI
                </button>
              )}
            </div>
          </div>

          <div className="card-header" style={{ marginTop: '0.75rem' }}>
            <h3 className="lesson-title" style={{ margin: 0 }}>
              Personalized Explanation
            </h3>
            <SpeakButton
              text={`${response.explanation}. ${
                response.keySteps?.length ? response.keySteps.join('. ') : ''
              }`}
              language={response.language || language}
              label="Read Explanation"
              compact
            />
          </div>
          <div className="lesson-body">{response.explanation}</div>

          {response.keySteps && response.keySteps.length > 0 && (
            <div className="tutor-block">
              <h4 className="tutor-subheading">Step-by-Step Guide</h4>
              <ol className="tutor-list">
                {response.keySteps.map((step, i) => (
                  <li key={i}>{step}</li>
                ))}
              </ol>
            </div>
          )}

          {response.commonMistakes && response.commonMistakes.length > 0 && (
            <div className="tutor-block">
              <h4 className="tutor-subheading">Mistakes &amp; Things to Watch Out For</h4>
              <ul className="tutor-list">
                {response.commonMistakes.map((mistake, i) => (
                  <li key={i}>{mistake}</li>
                ))}
              </ul>
            </div>
          )}

          {response.recommendedLessons && response.recommendedLessons.length > 0 && (
            <div className="tutor-block">
              <h4 className="tutor-subheading">Recommended Lessons for You</h4>
              <div className="topic-list">
                {response.recommendedLessons.map((rec) => (
                  <div key={rec.lessonId} className="topic-card">
                    <div className="card-header">
                      <div>
                        <span className="badge">{rec.subjectName}</span>{' '}
                        <strong>{rec.title}</strong>
                      </div>
                      <span className="pill pill-neutral">Class {rec.grade}</span>
                    </div>
                    <div className="history-row" style={{ padding: '0.35rem 0 0', borderBottom: 'none' }}>
                      <span className="stat-meta">{rec.reason}</span>
                      {onReviseLesson && (
                        <button
                          type="button"
                          className="btn btn-outline"
                          onClick={() => onReviseLesson(rec.lessonId)}
                        >
                          Open Lesson
                        </button>
                      )}
                    </div>
                  </div>
                ))}
              </div>
            </div>
          )}
        </section>
      )}
    </section>
  );
}
