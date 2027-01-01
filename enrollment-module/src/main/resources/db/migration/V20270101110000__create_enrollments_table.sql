-- A learner's request to join a course, and its review (enrollment-module).
-- learner_id is a logical reference to users.user_id (no FK, like course.instructor_id).
CREATE TABLE enrollments (
    enrollment_id    UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    learner_id       UUID        NOT NULL,
    course_id        UUID        NOT NULL REFERENCES course (course_id) ON DELETE CASCADE,
    status           VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    requested_at     TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    reviewed_by      UUID,
    reviewed_at      TIMESTAMP WITH TIME ZONE,
    rejection_reason VARCHAR(500),
    CONSTRAINT uq_enrollments_learner_course UNIQUE (learner_id, course_id),
    CONSTRAINT chk_enrollments_status CHECK (status IN ('PENDING', 'APPROVED', 'REJECTED', 'REVOKED'))
);

-- Review queues: by course and status, or all pending
CREATE INDEX idx_enrollments_course_status ON enrollments (course_id, status);
CREATE INDEX idx_enrollments_status ON enrollments (status);
