# Bureau and VPS setup changelog

## 13 December 2026 — Reusable skills

- Required a dedicated Bureau API endpoint for every skill converted to code in AGENTS.md and docs/workspace.md. Added a zero-model-call acceptance check and aligned docs/practice.md and STATUS.md.

## 13 December 2026 — Phase 1 review

- Added three scoped chat tickets to docs/tickets.md, the review status to STATUS.md and one future design footnote to docs/workspace.md. Ran the local Java suite with simulated chat responses.

## 13 December 2026 — Visual references

- Added Alex’s two interface references to docs/workspace.md and linked them from STATUS.md. The first design example explores a practice prompt within a phone conversation.

## 13 December 2026 — Optional practice

- Updated the practice spec, overview, workspace, “Explain a human handoff” ticket and status. Start with occasional pseudorandom prompts that the learner can skip. Defer progress metadata and personalised scheduling.

## 13 December 2026 — Phone and occupational workspace requirements

- Updated docs/bureau.md, docs/workspace.md and STATUS.md with phone acceptance checks, progress measurement, local execution and the metadata-only sync boundary. Proposed metrics await review.

## 13 December 2026 — Local login and persistent chat

- Switched pom.xml, Makefile, db/application.properties and src/bureau/Server.java to Spring Boot MVC and Security. Updated db/schema.sql, RunStore.java and Cli.java. Added ChatController.java, ChatSession.java, CodexChat.java and ConversationRepository.java under src/bureau/.
- Updated tests/BureauTest.java and tests/PersistenceTest.java. Added tests/TestServer.java and tests/ChatTest.java. Updated README.md, AGENTS.md, STATUS.md and docs/{bureau,tickets,workspace}.md. Repository access through a future frontend is recorded as a later feature.
- JAVA_HOME=/opt/rustrover/jbr make test passed all nine tests. A local login, new, say, restart, say and history check against a temporary database recovered the synthetic phrase. The initial sandbox blocked Codex state writes. The authorised retry used two live Codex turns. The temporary server was stopped.
- Each turn starts a Codex process and sends the selected conversation history. No VPS changes. To roll back, stop the server, back up the SQLite file and restore the earlier build and sources together. The previous store ignores the added account, conversation and message tables.

## 13 December 2026 — Typed SQLite queries

- Added pom.xml, db/schema.sql, Database.java and LoopRepository.java. Updated RunStore.java, Server.java, Makefile, bureau, .gitignore and PersistenceTest.java. README.md and STATUS.md document the build. AGENTS.md records the no-Python preference.
- Verified six Java tests with `make test`, then ran `make import`, `./bureau runs` and `./bureau run retry` on a temporary pre-change database. Replay preserved its SHA-256 digest. Generated classes live in target/ and Maven caches dependencies under .bureau/. To roll back, restore the previous build and Java sources together. The database format is compatible.

## 12 December 2026 — Store immutable recordings in SQLite

- Added src/bureau/RunStore.java and tests/PersistenceTest.java. Updated Makefile, demo.json, Snapshot.java, Server.java, Cli.java, BureauTest.java, README.md, docs/tickets.md and STATUS.md.
- Ran JAVA_HOME=/opt/rustrover/jbr make test (5 passed), make import against a temporary DB and ./bureau run retry across two starts without demo.json. The test database occupied 20 KiB. To switch back to earlier data, stop the server and use make serve DB=/path/to/backup.db. Keep the current database for recovery.

## 12 December 2026 — Verification scope

- Removed the Jenkins pipeline and XML reporting. Revisit CI if multiple contributors need independent checks on every push.

## 12 December 2026 — Java 25 backend and CLI

- Added docs/tickets.md, demo.json, src/bureau/{Snapshot,Run,Server,Cli}.java, bureau, tests/BureauTest.java and Makefile. Updated README.md, STATUS.md and the test-first rules in AGENTS.md.
- Verified with `JAVA_HOME=/opt/rustrover/jbr make test` and the CLI against a temporary loopback service. The local build keeps generated classes and two jars under .bureau/. Stop the foreground service with Ctrl+C to undo the runtime change. No persistent service or remote deployment was created.

## 12 December 2026 — Bureau priorities

- Replaced the backend-first sequence in [the overview](docs/bureau.md) with [loops](docs/loops.md), [practice](docs/practice.md) and [workspace](docs/workspace.md). Preserved the [prior design](docs/archive/bureau-backend.md).
- Updated README.md, AGENTS.md and STATUS.md to direct future work to the interactive demonstration and retire the Elsewhere backlog. Documentation only. Restore the previous overview from the archive and revert the entry-point edits to recover the earlier plan.

## Bureau local planning

- Defined local and cloud storage modes for the same API, with client-owned workspace files and request-scoped previews.

- Respecified Bureau around a local Java service and versioned API, with a thin CLI and a separate future VPS relay role. Added TEC-00 and moved UI work after the release-board API.

- Ported TEC-01 and TEC-02 from Python to Go. Retained the SQLite schema and CLI commands, verified compatibility with existing records, and deferred UI work.

- Added optional relay-only phone orchestration for work profiles, with approved learning metadata and company tickets kept on the desktop. Added TEC-36.

- Made desktop-only operation the default for work profiles and added a portal-free acceptance test to TEC-35.

- Specified portable loop exports and company-managed provider access via work profiles. Added TEC-34 and TEC-35.

- Added the medium-term Loop Builder design and TEC-31 through TEC-33 for bounded execution, authoring, and live inspection.

- Specified individual learner accounts, shared project authority, and account isolation checks for TEC-11, TEC-12, TEC-18 and TEC-22.

- Specified provider-neutral adapters, lazy directive loading, and per-step directive receipts. Added acceptance criteria to TEC-07, TEC-09 and TEC-14.

- Implemented TEC-01 and TEC-02 with a standard-library Python CLI, SQLite records, and version-scoped Markdown import. Verified with `python3 -m unittest discover -s tests -v`.

## 12 December 2026 — Bureau specification

- Chose **Bureau** as the product name and `bureau.alexander.fish` as the planned portal address. Added Alex’s records-update task to `STATUS.md`.

- Added the [Bureau spec](docs/bureau.md) with version-scoped ticket generation, spaced review and automation rules, desktop–portal handoff, and acceptance scenarios. Linked it from `STATUS.md`.
- Renamed the spec file to `docs/bureau.md` and recorded the first three tickets for allocation, with model recommendations and handoffs.
- Added a 30-ticket implementation backlog, a verification and model-routing format for generated tickets, and an example Viceroy ticket.

## 11 December 2026 — Qwen browser context troubleshooting

- Disabled Open WebUI Builtin Tools by default to reduce browser request size at 4K. Restarted WebUI, verified recovery, both Ollama models, and anonymous access denial. Browser prompt confirmation is pending.

## 11 December 2026 — Open WebUI HTTPS cutover

- Created a five-minute Caddy password gate for initial signup, then removed it after verifying a single admin and closed signup. Confirmed public HTTPS health, denied anonymous model access, and verified the portfolio and www redirect.

## 11 December 2026 — Private Open WebUI deployment

- Validated and started the pinned Open WebUI v0.14.0 image with a persistent volume and loopback publication. Confirmed the health endpoint and Docker-network access to both local models. The admin and public route checks are pending.

## 11 December 2026 — VPS audit and lightweight Ollama

- Completed the read-only audit from Codex using per-command approval for SSH. Recorded the findings and remaining gaps in `STATUS.md`.
- Stopped only Ollama, set its Compose context from 64000 to 4096, validated, and recreated with the existing image and model volume. Skipped a config backup as requested.
- Verified both installed models and a live 4096-token context. The 2B model returned the correct result in 3.74 s cold and used 3.23 GiB of the container's 5 GiB limit after loading. Rollback is recorded in `STATUS.md`.

## 11 December 2026 — Milestone 0 started

- Read `AGENTS.md` in full and created local `STATUS.md` and `CHANGELOG.md` to record the VPS audit and its handoff.
- Attempted the documented read-only SSH baseline. OpenSSH rejected a system configuration snippet. A retry using the user SSH configuration resolved the expected address, then failed at socket creation with `Operation not permitted`. See `STATUS.md` for commands and remaining checks.
- VPS health checks are pending. No remote files or services were changed, no remote resource impact was observed, and no VPS rollback is required.
- Retried with Alex's explicit `~/.ssh/al_arch` identity. The socket failed before authentication.
- Alex confirmed a successful ThinkPad terminal login via `ssh ovh`. Recorded the host and OS baseline from the login banner. A subsequent Codex retry still failed at socket creation.
- Recorded Alex's live host capacity, service state, listening sockets, and UFW results. Docker inventory needs a read-only retry using noninteractive sudo.
- The Docker retry confirmed Ollama 0.40.21, a localhost-only publication, the existing model volume and resource limits, and live context drift at 64000. Identified the extra loopback socket as containerd. No VPS mutation was made.
