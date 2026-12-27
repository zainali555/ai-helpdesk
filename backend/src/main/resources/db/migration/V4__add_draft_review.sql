-- The full text the AI was given, so agents can compare it with the draft.
ALTER TABLE ai_suggestion_sources ADD COLUMN content TEXT NOT NULL;

-- Empty until an agent sends a reply that started from the draft.
ALTER TABLE ai_suggestions ADD COLUMN draft_use TEXT CHECK (draft_use IN ('SENT_UNCHANGED', 'SENT_EDITED'));
