CREATE TABLE IF NOT EXISTS account (
    id TEXT PRIMARY KEY NOT NULL
);

CREATE TABLE IF NOT EXISTS conversation (
    id TEXT PRIMARY KEY NOT NULL,
    owner TEXT NOT NULL REFERENCES account(id),
    created_at TEXT NOT NULL
);

CREATE INDEX IF NOT EXISTS conversation_owner ON conversation(owner, created_at);

CREATE TABLE IF NOT EXISTS conversation_activity (
    conversation_id TEXT PRIMARY KEY NOT NULL REFERENCES conversation(id),
    completed_at TEXT NOT NULL
);

CREATE TABLE IF NOT EXISTS message (
    conversation_id TEXT NOT NULL REFERENCES conversation(id),
    position INTEGER NOT NULL CHECK (position >= 0),
    role TEXT NOT NULL CHECK (role IN ('user', 'assistant')),
    content TEXT NOT NULL,
    PRIMARY KEY (conversation_id, position)
);

CREATE TABLE IF NOT EXISTS chat_turn (
    id INTEGER PRIMARY KEY,
    conversation_id TEXT NOT NULL REFERENCES conversation(id),
    message_position INTEGER,
    started_at TEXT NOT NULL,
    duration_ms BIGINT NOT NULL CHECK (duration_ms >= 0),
    model TEXT,
    uncached_input_and_output_tokens BIGINT CHECK (uncached_input_and_output_tokens >= 0),
    error TEXT,
    CHECK ((error IS NULL) = (message_position IS NOT NULL)),
    FOREIGN KEY (conversation_id, message_position) REFERENCES message(conversation_id, position)
);

CREATE INDEX IF NOT EXISTS chat_turn_history ON chat_turn(conversation_id, id);
