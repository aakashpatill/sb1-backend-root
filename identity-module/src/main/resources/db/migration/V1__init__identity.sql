CREATE TABLE roles (
    role_id UUID PRIMARY KEY,
    role_name VARCHAR(50) NOT NULL UNIQUE
);

INSERT INTO roles (role_id, role_name) VALUES
                                           ('a11111-111-111-11111', 'STUDENT'),
                                           ('b22222-222-222-22222', 'INSTRUCTOR'),
                                           ('c33333-333-333-33333', 'ADMIN')
ON CONFLICT (role_name) DO NOTHING;

CREATE TABLE users (
    id UUID PRIMARY KEY ,
    name VARCHAR(255) NOT NULL ,
    email VARCHAR(255) NOT NULL UNIQUE ,
    status VARCHAR(50) NOT NULL DEFAULT 'ACTIVE',
    role_id UUID NOT NULL REFERENCES roles(role_id),
    created_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE user_identities (
    id UUID PRIMARY KEY,
    user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    provider VARCHAR(50) NOT NULL,
    provider_id VARCHAR(255),
    password VARCHAR(255),
    CONSTRAINT unique_user_provider UNIQUE (user_id, provider)
);

CREATE TABLE instructor_profiles (
    id UUID PRIMARY KEY,
    user_id UUID NOT NULL UNIQUE REFERENCES users(id) ON DELETE CASCADE,
    bio TEXT,
    expertise VARCHAR(255),
    linkedin_url VARCHAR(255),
    years_experience INT,
    approved_by_admin BOOLEAN DEFAULT FALSE
);


