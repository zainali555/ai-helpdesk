CREATE EXTENSION IF NOT EXISTS vector;

-- indexed_at is empty until the text is in vector_store. Clear it to index the row again.
CREATE TABLE help_articles (
    id         BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    slug       TEXT NOT NULL UNIQUE,
    title      TEXT NOT NULL,
    body       TEXT NOT NULL,
    indexed_at TIMESTAMPTZ
);

-- Only tickets that somebody chose as an example are ever shown to the AI for other tickets.
ALTER TABLE tickets ADD COLUMN ai_example BOOLEAN NOT NULL DEFAULT false;
ALTER TABLE tickets ADD COLUMN indexed_at TIMESTAMPTZ;

-- Suggestions are for agents only. The AI never writes to ticket_messages.
CREATE TABLE ai_suggestions (
    id           BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    ticket_id    BIGINT NOT NULL REFERENCES tickets ON DELETE CASCADE,
    status       TEXT NOT NULL CHECK (status IN ('PENDING', 'READY', 'FAILED')),
    category     TEXT CHECK (category IN ('ACCOUNT', 'HARDWARE', 'SOFTWARE', 'NETWORK', 'OTHER')),
    priority     TEXT CHECK (priority IN ('LOW', 'MEDIUM', 'HIGH', 'URGENT')),
    draft        TEXT,
    model        TEXT,
    error        TEXT,
    created_at   TIMESTAMPTZ NOT NULL,
    completed_at TIMESTAMPTZ
);

CREATE INDEX ai_suggestions_ticket_idx ON ai_suggestions (ticket_id);
CREATE INDEX ai_suggestions_pending_idx ON ai_suggestions (id) WHERE status = 'PENDING';

-- A copy of what the AI was given, so it stays correct if the article changes later.
CREATE TABLE ai_suggestion_sources (
    suggestion_id BIGINT NOT NULL REFERENCES ai_suggestions ON DELETE CASCADE,
    position      INTEGER NOT NULL,
    source_type   TEXT NOT NULL CHECK (source_type IN ('ARTICLE', 'TICKET')),
    source_id     BIGINT NOT NULL,
    title         TEXT NOT NULL,
    score         DOUBLE PRECISION NOT NULL,
    PRIMARY KEY (suggestion_id, position)
);

-- The layout Spring AI expects. nomic-embed-text produces 768 numbers. There is no approximate
-- index on purpose: with this few rows an exact search is fast and never misses a match.
CREATE TABLE vector_store (
    id        UUID PRIMARY KEY,
    content   TEXT,
    metadata  JSON,
    embedding VECTOR(768)
);
