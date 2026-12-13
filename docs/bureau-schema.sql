-- Bureau early SQLite design. Enable foreign_keys on every connection.
-- IDs are opaque strings. Dates use canonical UTC timestamps. The application
-- checks current workspace/project grants before reads, writes and aggregation.
PRAGMA foreign_keys = ON;
CREATE TABLE account(id TEXT PRIMARY KEY NOT NULL);
CREATE TABLE workspace(id TEXT PRIMARY KEY NOT NULL, storage_mode TEXT NOT NULL CHECK(storage_mode IN ('local','cloud')), policy_json TEXT NOT NULL CHECK(json_valid(policy_json)));
CREATE TABLE membership(workspace_id TEXT REFERENCES workspace, account_id TEXT REFERENCES account, PRIMARY KEY(workspace_id,account_id)) WITHOUT ROWID;
CREATE TABLE token(digest TEXT PRIMARY KEY NOT NULL, workspace_id TEXT NOT NULL, account_id TEXT NOT NULL, expires_at TEXT NOT NULL, revoked_at TEXT, FOREIGN KEY(workspace_id,account_id) REFERENCES membership ON DELETE CASCADE);
CREATE TABLE project(id TEXT PRIMARY KEY NOT NULL, workspace_id TEXT NOT NULL REFERENCES workspace, name TEXT NOT NULL, UNIQUE(workspace_id,id));
CREATE TABLE project_grant(workspace_id TEXT NOT NULL, project_id TEXT NOT NULL, account_id TEXT NOT NULL, role TEXT NOT NULL CHECK(role IN ('viewer','editor','owner')), PRIMARY KEY(project_id,account_id), FOREIGN KEY(workspace_id,account_id) REFERENCES membership ON DELETE CASCADE, FOREIGN KEY(workspace_id,project_id) REFERENCES project(workspace_id,id)) WITHOUT ROWID;

-- Only policy-approved snapshots enter this table. Inline preview bypasses it.
CREATE TABLE snapshot(project_id TEXT REFERENCES project, id TEXT, source_label TEXT NOT NULL, digest TEXT NOT NULL, content TEXT NOT NULL, PRIMARY KEY(project_id,id)) WITHOUT ROWID;
CREATE TABLE release_board(project_id TEXT REFERENCES project, version TEXT, revision INTEGER NOT NULL DEFAULT 0 CHECK(revision>=0), PRIMARY KEY(project_id,version)) WITHOUT ROWID;
-- Accepted plan revisions contain ordered requirements, decisions and original proposals.
CREATE TABLE plan(project_id TEXT, version TEXT, revision INTEGER, snapshot_id TEXT NOT NULL, actor TEXT NOT NULL REFERENCES account, body TEXT NOT NULL CHECK(json_valid(body)), PRIMARY KEY(project_id,version,revision), FOREIGN KEY(project_id,version) REFERENCES release_board, FOREIGN KEY(project_id,snapshot_id) REFERENCES snapshot) WITHOUT ROWID;
CREATE TABLE ticket(project_id TEXT, id TEXT, version TEXT NOT NULL, plan_revision INTEGER NOT NULL, requirement_key TEXT NOT NULL, deliverable_key TEXT NOT NULL, title TEXT NOT NULL, state TEXT NOT NULL, details TEXT NOT NULL CHECK(json_valid(details)), PRIMARY KEY(project_id,id), UNIQUE(project_id,version,requirement_key,deliverable_key), FOREIGN KEY(project_id,version,plan_revision) REFERENCES plan) WITHOUT ROWID;
-- Details hold dependency IDs, owner, verifier and context references. Validate all
-- referenced tickets in the project on write. Criterion revisions identify stale passes.
CREATE TABLE evidence(project_id TEXT, ticket_id TEXT, id TEXT, criterion_revision TEXT NOT NULL, tested_revision TEXT NOT NULL, result TEXT NOT NULL, artifact_ref TEXT NOT NULL, PRIMARY KEY(project_id,ticket_id,id), FOREIGN KEY(project_id,ticket_id) REFERENCES ticket) WITHOUT ROWID;
CREATE TABLE board_receipt(project_id TEXT REFERENCES project, actor TEXT REFERENCES account, request_key TEXT, request_digest TEXT NOT NULL, response TEXT NOT NULL CHECK(json_valid(response)), PRIMARY KEY(project_id,actor,request_key)) WITHOUT ROWID;
-- The board revision compare-and-set, plan, ticket changes and receipt share a transaction.

CREATE TABLE loop_version(project_id TEXT REFERENCES project, loop_id TEXT, version INTEGER CHECK(version>0), author TEXT NOT NULL REFERENCES account, definition TEXT NOT NULL CHECK(json_valid(definition) AND json_extract(definition,'$.schemaVersion') IS 1), PRIMARY KEY(project_id,loop_id,version)) WITHOUT ROWID;
CREATE TRIGGER loop_immutable BEFORE UPDATE ON loop_version BEGIN SELECT RAISE(ABORT,'append a new loop version'); END;
CREATE TABLE run(project_id TEXT, id TEXT, ticket_id TEXT NOT NULL, loop_id TEXT NOT NULL, loop_version INTEGER NOT NULL, actor TEXT NOT NULL REFERENCES account, target TEXT NOT NULL, started_at TEXT NOT NULL, finished_at TEXT, PRIMARY KEY(project_id,id), FOREIGN KEY(project_id,ticket_id) REFERENCES ticket, FOREIGN KEY(project_id,loop_id,loop_version) REFERENCES loop_version) WITHOUT ROWID;
CREATE TABLE attempt(project_id TEXT, run_id TEXT, id TEXT, step_key TEXT NOT NULL, state TEXT NOT NULL, model TEXT, started_at TEXT NOT NULL, finished_at TEXT, PRIMARY KEY(project_id,run_id,id), FOREIGN KEY(project_id,run_id) REFERENCES run) WITHOUT ROWID;
CREATE TABLE run_event(project_id TEXT, run_id TEXT, event_id TEXT, observed_at TEXT NOT NULL, payload TEXT NOT NULL CHECK(json_valid(payload)), PRIMARY KEY(project_id,run_id,event_id), FOREIGN KEY(project_id,run_id) REFERENCES run) WITHOUT ROWID;
CREATE TABLE estimate(project_id TEXT, ticket_id TEXT, revision INTEGER, currency TEXT NOT NULL, low_micros INTEGER NOT NULL CHECK(low_micros>=0), high_micros INTEGER NOT NULL CHECK(high_micros>=low_micros), assumptions TEXT NOT NULL, PRIMARY KEY(project_id,ticket_id,revision), FOREIGN KEY(project_id,ticket_id) REFERENCES ticket) WITHOUT ROWID;
-- One row per logical call. Upsert final billing over a tariff estimate on the same ID.
CREATE TABLE usage_call(project_id TEXT, call_id TEXT, run_id TEXT NOT NULL, attempt_id TEXT NOT NULL, incurred_at TEXT NOT NULL, basis TEXT NOT NULL CHECK(basis IN ('reported','rated','unknown')), currency TEXT, cost_micros INTEGER, units_json TEXT CHECK(json_valid(units_json)), tariff_ref TEXT, PRIMARY KEY(project_id,call_id), FOREIGN KEY(project_id,run_id,attempt_id) REFERENCES attempt, CHECK((basis='unknown' AND cost_micros IS NULL) OR (basis IN ('reported','rated') AND currency IS NOT NULL AND cost_micros IS NOT NULL AND cost_micros>=0)), CHECK(basis!='rated' OR tariff_ref IS NOT NULL)) WITHOUT ROWID;
CREATE INDEX usage_window ON usage_call(project_id,incurred_at);
-- Apply authorized project IDs and [from,until) to usage_call before grouping by
-- currency and basis. Unknowns with no currency remain visible. Sum only current
-- estimate revision per ticket, separately. Never join raw event rows to charges.
CREATE TABLE learning_record(account_id TEXT, workspace_id TEXT, concept TEXT, rubric_version TEXT, demonstrated_at TEXT, result TEXT NOT NULL, review_due TEXT NOT NULL, PRIMARY KEY(account_id,workspace_id,concept,rubric_version,demonstrated_at), FOREIGN KEY(workspace_id,account_id) REFERENCES membership ON DELETE CASCADE) WITHOUT ROWID;
-- Private learning records require an actor match. Project owner access is insufficient.
-- Deployment migrations, runner pairing and a hosted database engine are later decisions.
