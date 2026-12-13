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

CREATE TABLE IF NOT EXISTS loop_version (
    id TEXT NOT NULL,
    version INTEGER NOT NULL CHECK (version > 0),
    definition TEXT NOT NULL,
    PRIMARY KEY (id, version)
);

CREATE TABLE IF NOT EXISTS run (
    id TEXT PRIMARY KEY NOT NULL,
    loop_id TEXT NOT NULL,
    version INTEGER NOT NULL,
    observed_on TEXT NOT NULL,
    recording TEXT NOT NULL,
    options TEXT NOT NULL,
    decision TEXT NOT NULL,
    FOREIGN KEY (loop_id, version) REFERENCES loop_version(id, version)
);
