ALTER TABLE students
    ADD COLUMN IF NOT EXISTS role VARCHAR(20) NOT NULL DEFAULT 'STUDENT';

DO $$
BEGIN
    IF NOT EXISTS (
        SELECT 1
        FROM pg_constraint
        WHERE conname = 'chk_students_role'
    ) THEN
        ALTER TABLE students
            ADD CONSTRAINT chk_students_role CHECK (role IN ('STUDENT', 'TEACHER'));
    END IF;
END $$;
