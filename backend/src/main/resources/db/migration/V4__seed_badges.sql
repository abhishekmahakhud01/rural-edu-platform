-- Step 8: Seed achievement badge rules

INSERT INTO badges (code, name, description, rule_type, threshold, icon) VALUES
    ('FIRST_STEP', 'First Step', 'Complete your first lesson quiz.', 'QUIZZES_COMPLETED', 1, 'sparkles'),
    ('QUIZ_EXPLORER', 'Quiz Explorer', 'Complete 3 lesson quizzes.', 'QUIZZES_COMPLETED', 3, 'compass'),
    ('QUIZ_CHAMPION', 'Quiz Champion', 'Complete 10 lesson quizzes.', 'QUIZZES_COMPLETED', 10, 'trophy'),
    ('PERFECT_SCORE', 'Perfect Score', 'Answer 100% of questions correctly in a quiz.', 'PERFECT_QUIZZES', 1, 'star'),
    ('RISING_STAR', 'Rising Star', 'Earn at least 50 total learning points.', 'TOTAL_POINTS', 50, 'award'),
    ('KNOWLEDGE_MASTER', 'Knowledge Master', 'Earn at least 150 total learning points.', 'TOTAL_POINTS', 150, 'crown'),
    ('STREAK_3', '3-Day Streak', 'Practice quizzes for 3 consecutive days.', 'STREAK_DAYS', 3, 'flame'),
    ('STREAK_7', '7-Day Streak', 'Practice quizzes for 7 consecutive days.', 'STREAK_DAYS', 7, 'fire')
ON CONFLICT (code) DO NOTHING;
