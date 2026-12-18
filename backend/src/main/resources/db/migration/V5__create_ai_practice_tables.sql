-- Step 12: Tables for AI-generated practice sessions and questions

CREATE TABLE ai_practice_sessions (
    id BIGSERIAL PRIMARY KEY,
    student_id BIGINT NOT NULL REFERENCES students(id) ON DELETE CASCADE,
    subject_name VARCHAR(80) NOT NULL,
    topic VARCHAR(120) NOT NULL,
    grade INTEGER NOT NULL CHECK (grade BETWEEN 5 AND 10),
    powered_by VARCHAR(30) NOT NULL,
    completed BOOLEAN NOT NULL DEFAULT FALSE,
    score INTEGER,
    total_questions INTEGER NOT NULL CHECK (total_questions > 0),
    points_earned INTEGER NOT NULL DEFAULT 0,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    completed_at TIMESTAMPTZ
);

CREATE TABLE ai_practice_questions (
    id BIGSERIAL PRIMARY KEY,
    session_id BIGINT NOT NULL REFERENCES ai_practice_sessions(id) ON DELETE CASCADE,
    question_text TEXT NOT NULL,
    option_a VARCHAR(255) NOT NULL,
    option_b VARCHAR(255) NOT NULL,
    option_c VARCHAR(255) NOT NULL,
    option_d VARCHAR(255) NOT NULL,
    correct_option VARCHAR(1) NOT NULL CHECK (correct_option IN ('A', 'B', 'C', 'D')),
    explanation TEXT
);

CREATE INDEX idx_ai_practice_sessions_student ON ai_practice_sessions (student_id, created_at DESC);
CREATE INDEX idx_ai_practice_questions_session ON ai_practice_questions (session_id);
