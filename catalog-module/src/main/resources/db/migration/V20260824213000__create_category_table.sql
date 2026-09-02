CREATE TABLE category (
    category_id UUID PRIMARY KEY,
    category_name VARCHAR(255) NOT NULL,
    description TEXT,
    display_order INT NOT NULL DEFAULT 0,
    active BOOLEAN NOT NULL DEFAULT TRUE
);