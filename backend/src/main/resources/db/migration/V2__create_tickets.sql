CREATE TABLE tickets (
    id             BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    title          TEXT NOT NULL,
    description    TEXT NOT NULL,
    status         TEXT NOT NULL CHECK (status IN ('OPEN', 'IN_PROGRESS', 'RESOLVED')),
    category       TEXT CHECK (category IN ('ACCOUNT', 'HARDWARE', 'SOFTWARE', 'NETWORK', 'OTHER')),
    priority       TEXT CHECK (priority IN ('LOW', 'MEDIUM', 'HIGH', 'URGENT')),
    created_by_id  BIGINT NOT NULL REFERENCES users,
    assigned_to_id BIGINT REFERENCES users,
    created_at     TIMESTAMPTZ NOT NULL,
    updated_at     TIMESTAMPTZ NOT NULL,
    resolved_at    TIMESTAMPTZ,
    version        INTEGER NOT NULL
);

CREATE INDEX tickets_created_by_idx ON tickets (created_by_id);
CREATE INDEX tickets_status_idx ON tickets (status);

-- Everything in this table is visible to the user who created the ticket.
CREATE TABLE ticket_messages (
    id         BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    ticket_id  BIGINT NOT NULL REFERENCES tickets ON DELETE CASCADE,
    author_id  BIGINT NOT NULL REFERENCES users,
    body       TEXT NOT NULL,
    created_at TIMESTAMPTZ NOT NULL
);

CREATE INDEX ticket_messages_ticket_idx ON ticket_messages (ticket_id);
