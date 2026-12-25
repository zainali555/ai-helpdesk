CREATE TABLE users (
    id            BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    email         TEXT NOT NULL,
    display_name  TEXT NOT NULL,
    password_hash TEXT NOT NULL,
    role          TEXT NOT NULL CHECK (role IN ('USER', 'AGENT'))
);

-- Emails are compared without regard to case, so uniqueness must be too.
CREATE UNIQUE INDEX users_email_key ON users (lower(email));
