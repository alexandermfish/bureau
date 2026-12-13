# Bureau and VPS setup changelog

## 13 December 2026 — Reduce the local lab to chat and observation

Parked Allocator.java, AllocatorTest.java and tools/web/public/demo.json. Removed planning activity from Activity.java and ActivityFilter.java, planning commands from tools/cli.ts and tools/web/public/{app.js,index.html}, unused request mounts from tools/compose.yaml and planning access from tools/web/Caddyfile. Updated ActivityTest and WebCliTest. Existing chat API, authentication and storage are unchanged.

Updated README.md, tools/README.md, docs/bureau.md, docs/devops.md and STATUS.md. Moved the historical section of AGENTS.md verbatim to docs/archive/vps-brief.md. The planning contract remains a historical reference.

The retired POST returned 400 before cleanup and 404 afterwards. A clean Java 25 make test passed 17 tests with Node and local Caddy. No live model, database migration or deployment. For local recovery, extract the pre-core files.tar.gz backup under .bureau into a separate directory, compare changes and restore the planning sources, tests, demo and client changes together. Rebuild with an empty target directory.

## 13 December 2026 — Simplify the local CLI lab

Retired the recorded loop demo, including `make import`, `./bureau runs`, `./bureau run ID` and the demo runs API. Removed LoopRepository, Run, RunStore, Snapshot, their six tests in BureauTest and PersistenceTest, and the root demo.json. Trimmed Makefile, Server.java, Cli.java and db/schema.sql. New databases omit the recording tables. No tables are dropped.

Removed the superseded docs/bureau-api.json, docs/bureau-schema.sql and docs/archive/bureau-backend.md. Updated README.md, docs/bureau.md, docs/tickets.md, docs/planning/allocator.md and STATUS.md. The browser sample in tools/web/public remains available.

Added a regression check in tests/ChatTest.java. The demo route returned 200 before removal and 404 afterwards. Java 25 `make test` passed all 22 checks with Node 24 and local Caddy enabled. The Node allocation sample and activity poll returned 200 without a model. A synthetic old database retained its SHA-256 digest. No services deployed. To recover the prototype, consult revision `600ea5c` and rebuild from an empty target directory. Preserve newer chat and authentication changes when restoring shared files.

## 13 December 2026 — DevOps ledger

Added [the operations guide and decision history](docs/devops.md), linked it from README.md and STATUS.md, and added upkeep instructions to AGENTS.md. Based on local configuration and previous deployment checks. Documentation only. No live changes or new infrastructure verification.

## 13 December 2026 — Simplify sign-in and limit retries

Updated src/bureau/BrowserSession.java, tests/WebCliTest.java, tools/web/set-password, tools/web/public/login.js, tools/README.md and STATUS.md. Java 25 make test with Node and Caddy passed 27 tests including timeout expiry. Backed up the previous class, helper and script under ~/infrastructure/bureau/login-timeout/backup on ovh. Installed replacements in runtime/classes/bureau, tools/web and tools/web/public plus /srv/bureau/login.js. Restarted only api. Public script and class checksums match, /cli returned 303, memory 160 MiB. No live lockout induced. Roll back by restoring those three files including the public copy and restarting api.

## 13 December 2026 — Bureau sign-in page

- Added src/bureau/BrowserSession.java, tools/web/public/login.html and login.js. Updated db/application.properties, tests/WebCliTest.java, tools/web/Caddyfile, set-password, public/index.html, app.js, style.css, tools/README.md and STATUS.md. All 26 Java tests passed with Node and Caddy enabled.
- Updated ~/infrastructure/bureau/runtime/classes and tools/web, /srv/bureau and /etc/caddy/bureau/site.conf. Restarted only Bureau, validated Caddy and reloaded. Docker stats showed 184 MiB of 768 MiB. HTTPS checks returned 303 then 200, session creation 204, activity 200, logout 204 and activity 401. Removed temporary login. Verified helper separately with mode 600. Personal passphrase pending.
- Rollback requires restoring the previous site.conf, web files and application.properties from ~/infrastructure/bureau/session-release/backup, removing BrowserSession.class, restarting the API and validating and reloading Caddy. The old Basic Auth hash was random and needs resetting before use.

## 13 December 2026 — Browser terminal with Basic Auth

- Added tools/web/ (Caddyfile, compose.override.yaml, public assets, set-password) and tests/WebCliTest.java. Pinned Java in tools/compose.yaml and updated tools/README.md and STATUS.md. Java 25 make test with BUREAU_TEST_CADDY and BUREAU_TEST_NODE passed all 26 tests. Node syntax and Bash syntax checks passed.
- Installed ~/infrastructure/bureau on ovh with runtime, data, Compose files, non-secret .env and tools/web. Generated ~/.config/bureau/bureau.token, installed /srv/bureau and /etc/caddy/bureau/{site,api,login}.conf, added a site import to /etc/caddy/Caddyfile. Validated Compose and Caddy, started bureau-api-1 and reloaded Caddy. API memory 172 MiB of 768 MiB. ss confirmed loopback only. Anonymous API 401, authenticated 200. HTTPS curl with temporary credentials returned 200 for terminal, assets, activity and sample allocation. External unauthenticated terminal 401, direct API 404. No live model calls.
- Rollback by removing the Bureau import, validating and reloading Caddy, then running sudo docker compose down from ~/infrastructure/bureau. Compare against /etc/caddy/Caddyfile.pre-bureau-1797156670 before restoring to preserve later edits. Keep the database and secrets private. DNS remains user-managed.

## 13 December 2026 — Terminal for endpoint testing

- Added tools/cli.ts, tools/compose.yaml, tools/README.md and tests/LiteCliTest.java. Updated STATUS.md and CHANGELOG.md. Run `BUREAU_TEST_NODE="$(command -v node)" make test` with Java 25. All 25 tests passed. Local curl returned 401 without auth and 200 for authenticated allocation. The CLI uses Node’s built-in fetch for each HTTP request. The terminal integration test runs with an empty executable search directory. Idle polling runs every five seconds, active polling every half second.
- Read-only SSH checks confirmed the expected host, 6.2 GiB available RAM and 43 GiB free disk. Open WebUI and Ollama remain on their existing loopback ports. No remote changes or resource impact from deployment. Compose remains unverified. Stop the local CLI with q. Proposed deployment limits and rollback are in tools/compose.yaml and tools/README.md.

## 13 December 2026 — Independent Bureau handoffs

- Replaced the three planning stages in docs/planning/ with Observer, Adviser and Allocator briefs and revised examples. Separated reasoning from execution in docs/bureau.md. Updated README.md, AGENTS.md, STATUS.md and docs/tickets.md. Documentation only.

## 13 December 2026 — Reviewable planning

- Refocused docs/bureau.md on three independent planning briefs under docs/planning/. Added a read-only HTTP contract and five JSON examples. Updated README.md, AGENTS.md, docs/tickets.md and STATUS.md to point new threads at the briefs. This is a documentation milestone.

## 13 December 2026 — Chat interface

- Defined conversational defaults, requested code examples and an explicit handoff to project work in docs/workspace.md. Linked the proposal from docs/bureau.md and STATUS.md.

## 13 December 2026 — Codex allowance design

- Added docs/codex-allowance.md and linked it from the workspace spec and status. Defined a zero-inference lookup and account-level sampling alongside turn history.

## 13 December 2026 — Know what happened on every turn (B10)

- Added chat_turn and its index in db/schema.sql. Updated ChatController, ConversationRepository and CodexChat. Added ModelReply and CodexSummary. Updated Java test doubles and added TurnHistoryTest. Documented the endpoint in README.md, STATUS.md and docs/tickets.md.
- Java 25 make test passed 14 tests. Four simulated curl turns across restart produced four records and three message pairs. A copied older database returned its prior messages and an empty turn history. Both SQLite integrity and foreign-key checks passed.
- One metadata row per finished attempt. No extra inference. To roll back, stop Bureau and restore the earlier Java sources, tests and schema together. The prior backend can ignore the added table and index.

## 13 December 2026 — Local chat API

- **Find the right conversation (B07).** Added conversation_activity in db/schema.sql and local labels in ConversationRepository, ChatController, Cli and ChatSession. ChatTest verifies privacy and ordering across restart.
- **Prevent overlapping sends and limit prompt size (B08).** ChatController checks the exact bytes prepared by CodexChat and releases the per-chat guard after failures. TurnTest and TestServer exercise concurrent requests and multibyte input.
- **Resume a conversation through the HTTP API (B09).** Documented curl commands and added error details. Updated AGENTS.md, README.md, STATUS.md and docs/tickets.md. No web page or remote service.
- JAVA_HOME=/opt/rustrover/jbr make test passed 12 tests. Four fake turns across two server starts saved eight messages. Verified recent ordering with curl and the CLI. No paid inference. To revert, restore the earlier Java sources, schema and tests together. The extra activity table can remain in existing databases.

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
