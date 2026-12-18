import { useEffect, useState } from 'react';
import {
  fetchTopicAnalysis,
  generateAiPractice,
  submitAiPractice,
} from '../api/client';
import { getCachedValue, setCachedValue } from '../utils/tabCache';
import SpeakButton from './SpeakButton';
import VoiceInputButton from './VoiceInputButton';

const OPTION_KEYS = [
  { key: 'A', field: 'optionA' },
  { key: 'B', field: 'optionB' },
  { key: 'C', field: 'optionC' },
  { key: 'D', field: 'optionD' },
];

const QUESTION_PRESETS = [3, 5, 10, 15, 20];
const DIFFICULTIES = [
  { value: 'MIXED', label: 'Mixed' },
  { value: 'EASY', label: 'Easy' },
  { value: 'MEDIUM', label: 'Medium' },
  { value: 'HARD', label: 'Hard' },
];

export default function AiPracticeView({
  token,
  initialTopic = '',
  language = 'en',
  onPracticeCompleted,
}) {
  const [analysis, setAnalysis] = useState(() => getCachedValue(token, 'insights'));
  const [topic, setTopic] = useState(initialTopic);
  const [questionCount, setQuestionCount] = useState(3);
  const [customCountMode, setCustomCountMode] = useState(false);
  const [difficulty, setDifficulty] = useState('MIXED');
  const [customFocus, setCustomFocus] = useState('');
  const [practiceQuiz, setPracticeQuiz] = useState(null);
  const [selected, setSelected] = useState({});
  const [result, setResult] = useState(null);
  const [generating, setGenerating] = useState(false);
  const [submitting, setSubmitting] = useState(false);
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
        // Student may not have quiz history yet
      });
    return () => {
      cancelled = true;
    };
  }, [token, initialTopic]);

  async function handleGenerate(event, overrideTopic = null) {
    if (event) {
      event.preventDefault();
    }
    const parsedCount = Number(questionCount);
    if (!Number.isInteger(parsedCount) || parsedCount < 1 || parsedCount > 20) {
      setError('Please choose between 1 and 20 practice questions.');
      return;
    }

    const targetTopic = overrideTopic !== null ? overrideTopic : topic;
    setGenerating(true);
    setError('');
    setResult(null);
    setSelected({});
    try {
      const data = await generateAiPractice(token, {
        topic: targetTopic || null,
        questionCount: parsedCount,
        difficulty,
        customFocus: customFocus.trim() || null,
        language,
      });
      setPracticeQuiz(data);
      if (data.topic && !targetTopic) {
        setTopic(data.topic);
      }
    } catch (err) {
      const details = err.fieldErrors ? Object.values(err.fieldErrors).filter(Boolean).join(' • ') : '';
      setError(details || err.message || 'Could not generate AI practice questions.');
    } finally {
      setGenerating(false);
    }
  }

  async function handleSubmit(event) {
    event.preventDefault();
    if (!practiceQuiz) {
      return;
    }

    const answers = practiceQuiz.questions.map((q) => ({
      questionId: q.id,
      selectedOption: selected[q.id] || '',
    }));

    if (answers.some((a) => !a.selectedOption)) {
      setError('Please answer every practice question before submitting.');
      return;
    }

    setSubmitting(true);
    setError('');
    try {
      const res = await submitAiPractice(token, practiceQuiz.sessionId, answers);
      setResult(res);
      if (onPracticeCompleted) {
        onPracticeCompleted(res);
      }
    } catch (err) {
      setError(err.message || 'Could not validate practice answers.');
    } finally {
      setSubmitting(false);
    }
  }

  return (
    <section className="practice-section">
      <section className="card">
        <div className="card-header">
          <div>
            <h2 className="card-title">AI Practice Quiz Generator</h2>
            <p className="stat-meta">
              Customize your topic, question count (1–20), difficulty, and focus style. Earn +5 pts per right answer.
            </p>
          </div>
          <span className="badge">AI Practice</span>
        </div>

        {analysis && analysis.weakTopics && analysis.weakTopics.length > 0 && (
          <div style={{ marginBottom: '0.9rem' }}>
            <div className="stat-label" style={{ marginBottom: '0.4rem' }}>
              Practice Your Weak Topics
            </div>
            <div className="subject-pills">
              {analysis.weakTopics.map((wt) => (
                <button
                  key={`${wt.subjectName}-${wt.topic}`}
                  type="button"
                  className={`pill-btn ${topic === wt.topic ? 'pill-btn-active' : ''}`}
                  onClick={() => {
                    setTopic(wt.topic);
                    handleGenerate(null, wt.topic);
                  }}
                >
                  {wt.topic} ({wt.accuracyPercent}%)
                </button>
              ))}
            </div>
          </div>
        )}

        <form onSubmit={(e) => handleGenerate(e, null)} className="form">
          <div className="field">
            <div className="field-label-row">
              <label htmlFor="practice-topic">Topic (leave blank to auto-pick your weakest topic)</label>
              <VoiceInputButton
                language={language}
                label="Speak Topic"
                onTranscript={(text) => setTopic(text)}
              />
            </div>
            <input
              id="practice-topic"
              type="text"
              value={topic}
              onChange={(e) => setTopic(e.target.value)}
              placeholder="e.g. Fractions & Decimals, Trigonometry, Active and Passive Voice"
            />
          </div>

          <div className="field">
            <label>Number of Questions</label>
            <div className="subject-pills" role="group" aria-label="Number of Questions">
              {QUESTION_PRESETS.map((preset) => {
                const active = !customCountMode && Number(questionCount) === preset;
                return (
                  <button
                    key={preset}
                    type="button"
                    className={`pill-btn ${active ? 'pill-btn-active' : ''}`}
                    onClick={() => {
                      setCustomCountMode(false);
                      setQuestionCount(preset);
                    }}
                  >
                    {preset} Questions
                  </button>
                );
              })}
              <button
                type="button"
                className={`pill-btn ${customCountMode ? 'pill-btn-active' : ''}`}
                onClick={() => setCustomCountMode(true)}
              >
                Custom (1–20)
              </button>
            </div>
            {customCountMode && (
              <input
                id="practice-count-custom"
                type="number"
                min={1}
                max={20}
                value={questionCount}
                onChange={(e) => setQuestionCount(e.target.value)}
                placeholder="Enter 1 to 20"
                style={{ marginTop: '0.45rem', maxWidth: '180px' }}
              />
            )}
          </div>

          <div className="field">
            <label>Difficulty Level</label>
            <div className="subject-pills" role="group" aria-label="Difficulty Level">
              {DIFFICULTIES.map((item) => (
                <button
                  key={item.value}
                  type="button"
                  className={`pill-btn ${difficulty === item.value ? 'pill-btn-active' : ''}`}
                  onClick={() => setDifficulty(item.value)}
                >
                  {item.label}
                </button>
              ))}
            </div>
          </div>

          <div className="field">
            <div className="field-label-row">
              <label htmlFor="practice-focus">Custom Question Focus (optional)</label>
              <VoiceInputButton
                language={language}
                label="Speak Focus"
                onTranscript={(text) =>
                  setCustomFocus((prev) => (prev ? `${prev} ${text}` : text))
                }
              />
            </div>
            <input
              id="practice-focus"
              type="text"
              maxLength={300}
              value={customFocus}
              onChange={(e) => setCustomFocus(e.target.value)}
              placeholder="e.g. Word problems, definitions, real-life village examples, or step-by-step numericals"
            />
          </div>

          {error && <div className="error-box">{error}</div>}

          <button type="submit" className="btn btn-full" disabled={generating}>
            {generating
              ? 'Generating Practice Questions...'
              : `Generate ${questionCount || 3} Practice Question${Number(questionCount) === 1 ? '' : 's'}`}
          </button>
        </form>
      </section>

      {result ? (
        <section className="card tab-panel-enter">
          <div className="card-header">
            <span className="badge">
              {result.subjectName} • {result.topic}
            </span>
            <button
              type="button"
              className="btn"
              onClick={() => handleGenerate(null, result.topic)}
              disabled={generating}
            >
              {generating ? 'Generating...' : 'Generate New Practice Set'}
            </button>
          </div>

          <div className="result-banner">
            <div className="lesson-meta">
              <span className="pill pill-up">+{result.pointsEarned} pts earned</span>
              <span className="pill pill-neutral">Total: {result.totalPoints} pts</span>
            </div>
            <h3 className="result-score">
              Practice Score: {result.score} / {result.totalQuestions} ({result.scorePercent}%)
            </h3>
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
      ) : practiceQuiz ? (
        <section className="card tab-panel-enter">
          <div className="card-header">
            <div className="lesson-meta" style={{ marginBottom: 0 }}>
              <span className="badge">{practiceQuiz.subjectName}</span>
              <span className="pill pill-neutral">Class {practiceQuiz.grade}</span>
              <span className="pill pill-neutral">{practiceQuiz.topic}</span>
            </div>
            <span
              className={`pill ${practiceQuiz.poweredBy === 'GEMINI' ? 'pill-up' : 'pill-loading'}`}
            >
              {practiceQuiz.poweredBy === 'GEMINI' ? 'Generated by Gemini AI' : 'Offline Practice'}
            </span>
          </div>

          <form onSubmit={handleSubmit} className="quiz-form">
            {practiceQuiz.questions.map((question, idx) => (
              <fieldset key={question.id} className="question-block">
                <legend className="question-legend">
                  {idx + 1}. {question.questionText}
                </legend>
                <div style={{ marginTop: '0.35rem' }}>
                  <SpeakButton
                    text={`${question.questionText}. Option A: ${question.optionA}. Option B: ${question.optionB}. Option C: ${question.optionC}. Option D: ${question.optionD}.`}
                    language={practiceQuiz.language || language}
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
                          name={`practice-${question.id}`}
                          value={key}
                          checked={checked}
                          onChange={() =>
                            setSelected((prev) => ({ ...prev, [question.id]: key }))
                          }
                        />
                        <span className="option-key">{key}.</span>
                        <span>{question[field]}</span>
                      </label>
                    );
                  })}
                </div>
              </fieldset>
            ))}

            <button
              type="submit"
              className="btn btn-full"
              disabled={
                submitting ||
                Object.keys(selected).length < practiceQuiz.questions.length
              }
            >
              {submitting ? 'Validating Answers...' : 'Submit Practice Answers'}
            </button>
          </form>
        </section>
      ) : null}
    </section>
  );
}
