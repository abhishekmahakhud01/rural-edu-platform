-- Feature 1: Store each student's preferred regional language (en, hi, mr, ta, te, bn)

ALTER TABLE students
    ADD COLUMN preferred_language VARCHAR(20) NOT NULL DEFAULT 'en';
