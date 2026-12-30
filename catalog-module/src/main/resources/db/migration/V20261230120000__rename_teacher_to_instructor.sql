-- Course owners are called instructors (previously teachers).
ALTER TABLE course RENAME COLUMN teacher_id TO instructor_id;
ALTER INDEX idx_course_teacher RENAME TO idx_course_instructor;
