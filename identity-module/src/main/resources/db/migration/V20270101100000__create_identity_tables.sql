-- Accounts, their platform roles and refresh-token sessions (identity-module).
-- course.instructor_id and enrollments.learner_id stay logical references (no FK to users), so the
-- catalog module's schema does not depend on this one.

CREATE TABLE users (
    user_id                UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    email                  VARCHAR(320)  NOT NULL UNIQUE,
    password_hash          VARCHAR(255),
    google_sub             VARCHAR(255)  UNIQUE,
    full_name              VARCHAR(150)  NOT NULL,
    avatar_url             VARCHAR(1024),
    email_verified         BOOLEAN       NOT NULL DEFAULT FALSE,
    status                 VARCHAR(20)   NOT NULL DEFAULT 'ACTIVE',
    instructor_status      VARCHAR(20)   NOT NULL DEFAULT 'NONE',
    instructor_reviewed_by UUID          REFERENCES users (user_id) ON DELETE SET NULL,
    instructor_reviewed_at TIMESTAMP WITH TIME ZONE,
    instructor_reject_note VARCHAR(500),
    created_at             TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at             TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    -- The application stores emails trimmed and lower-cased
    CONSTRAINT chk_users_email_normalized CHECK (email = LOWER(BTRIM(email))),
    -- Every account can sign in somehow: a password, Google, or both
    CONSTRAINT chk_users_has_credential CHECK (password_hash IS NOT NULL OR google_sub IS NOT NULL),
    CONSTRAINT chk_users_status CHECK (status IN ('ACTIVE', 'SUSPENDED')),
    CONSTRAINT chk_users_instructor_status CHECK (instructor_status IN ('NONE', 'PENDING', 'APPROVED', 'REJECTED'))
);

CREATE UNIQUE INDEX ux_users_email_lower ON users (LOWER(email));
CREATE INDEX idx_users_instructor_status ON users (instructor_status);

CREATE TABLE user_roles (
    user_id    UUID        NOT NULL REFERENCES users (user_id) ON DELETE CASCADE,
    role       VARCHAR(32) NOT NULL,
    -- Filled by the database: the JPA element collection only writes (user_id, role)
    granted_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (user_id, role),
    CONSTRAINT chk_user_roles_role CHECK (role IN ('LEARNER', 'INSTRUCTOR', 'ADMIN'))
);

-- Only the SHA-256 hex hash of each opaque refresh token is stored.
-- Tokens rotate on every refresh; all tokens descending from one login share a family_id,
-- so reuse of a rotated token can revoke the whole family.
CREATE TABLE refresh_tokens (
    token_id         UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id          UUID        NOT NULL REFERENCES users (user_id) ON DELETE CASCADE,
    token_hash       VARCHAR(64) NOT NULL UNIQUE,
    family_id        UUID        NOT NULL,
    expires_at       TIMESTAMP WITH TIME ZONE NOT NULL,
    revoked_at       TIMESTAMP WITH TIME ZONE,
    replaced_by_hash VARCHAR(64),
    created_at       TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_refresh_tokens_user ON refresh_tokens (user_id);
CREATE INDEX idx_refresh_tokens_family ON refresh_tokens (family_id);
