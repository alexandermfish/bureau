# Bureau status

13 December 2026 — Local [chat lab](docs/bureau.md). Chat, activity and turn history remain. The planning experiment and its terminal commands are parked. A clean build passed 17 tests with simulated chat, Node and local Caddy. The VPS still has its earlier deployment as far as the last recorded check shows. No live check or deployment in this pass.

13 December 2026 — Local checkout only. The [CLI lab](README.md#inspect-a-request-without-a-model) retains chat, activity and the allocation sample. Removed the recorded loop demo. All 22 current tests passed with Node and Caddy enabled. Starting the server and running the sample left a temporary database containing an old recording byte-for-byte unchanged. No deployment or data migration.

See the [DevOps ledger](docs/devops.md) for the request path, Docker decisions, service checks and recovery procedures. The history reflects recorded observations through 13 December 2026.

13 December 2026 — Deployed shorter passphrase support and a 60-second lockout after three consecutive failures. Personal login still unset. Verified the helper with a short random input in a temporary VPS directory. All 27 tests passed locally.

13 December 2026 — Bureau's passphrase form replaces Basic Auth. Public HTTPS redirected to /cli/login with no Basic challenge. Verified temporary sign-in, activity access, sign-out and denial after logout on the VPS. The test credential was removed. Set the first personal passphrase using [the SSH helper](tools/README.md#web-terminal-on-the-vps). All 26 tests passed.

13 December 2026 — [HTTPS terminal](tools/README.md#web-terminal-on-the-vps) deployed at https://bureau.alexander.fish/cli. Set the personal passphrase over SSH before use. API loopback and authenticated activity verified. Sample allocation returned 200 via Caddy. No provider or adviser installed. Both authoritative DNS servers returned 51.161.179.46 for bureau. Laptop resolver still cached NXDOMAIN at handoff, so HTTPS was checked with curl --resolve. Elsewhere returned 200 when addressed directly but its authoritative DNS lookup returned NXDOMAIN. No DNS edits by Codex.

13 December 2026 — [Bureau terminal](tools/README.md) tested locally with Node 24 built-in fetch and Java 25. All 25 tests passed with BUREAU_TEST_NODE enabled. The packaged API read a temporary owner-only token from a Spring config tree. Activity required authentication and sample allocation succeeded. SSH inspection found no listener on 8765 or installed Java, Node or Codex on the VPS PATH. Private Compose deployment awaits approval. No VPS changes, provider login or live inference. The drafting controller was absent from this build.

**Current milestone — visible, reviewable delegation.** [The Observer](docs/planning/observer.md), [The Adviser](docs/planning/adviser.md) and [The Allocator](docs/planning/allocator.md) are independent implementation briefs. The [shared contract](docs/planning/contract.md) describes proposed endpoints. Reasoning uses the injected model. Execution remains a recommendation.

Use the same working snapshot for all three threads. At briefing time the turn-history changes, including ModelReply.java, and the new specs were outside HEAD. Verify the files are present before using a separate checkout.

## Existing foundation and later proposals

The [Chat interface and handoff](docs/workspace.md#chat--think-it-through) are proposed. Current delivery remains API-only.

[Know how much Codex allowance remains](docs/codex-allowance.md) is proposed. The local Codex account query was verified. The Bureau endpoint and sampling are pending.

13 December 2026 — [Know what happened on every turn](README.md#inspect-a-conversations-turns) is implemented. Four simulated attempts survived restart with model, duration, nullable usage and safe errors. All 14 Java tests passed. The adapter was checked against Codex 0.177.4 source and a local stand-in. Live provider output remains unverified for this change.

[Turning repeatable skills into API endpoints](docs/workspace.md#turn-repeatable-skills-into-api-endpoints) is a standing design directive. Skill endpoints and automatic selection are future work.

[Phase 1](docs/tickets.md) passed 12 Java tests and a four-turn curl check with a simulated provider. Recent conversation summaries, per-chat send guards and a configurable UTF-8 input limit are active. The local API returned 401, 409 and 413 as expected. Frontend work is deferred.

The [visual stretch goal](docs/workspace.md#visual-stretch-goal) draws on *ZERO PARADES* and *Disco Elysium*.

The first [practice prompts](docs/practice.md) will be optional and pseudorandom. Personal progress metadata, rank and spaced repetition are deferred. The parked “Explain a human handoff” fixture explores that later behaviour.

13 December 2026 — Spring Boot 4.2.0, Java 25, jOOQ and SQLite. The CLI supports one local identity (Alex), bearer login, saved threads and chat through the signed-in Codex CLI. A real synthetic exchange recovered the requested phrase after restarting the server. See [local commands](README.md).

The loop prototype is parked and available via explicit import. The [workspace spec](docs/workspace.md) covers phone use, progress measures, personal VPS hosting and local-only occupational execution. These are design requirements. The CLI currently sends the selected conversation to Codex and is for personal use. Occupational isolation, metadata sync and phone access are pending. Decide the sync allowlist and work-device connection method before implementation.

## Historical VPS work

These are dated observations. The Elsewhere roadmap is retired. The previous deployment may still be running. Any decommissioning or hostname change requires a separate decision.

## Milestone 0 — VPS audit complete

- Codex connected through per-command approval outside the sandbox as `ubuntu@vps-153f5185`. The normal sandbox rejected the systemd SSH config fragment. `sudo -n true` passed.
- Ubuntu 26.04.1 LTS, kernel 7.0.0-48-generic, 4 CPUs, 7.6 GiB RAM (6.9 GiB available before inference), 2 GiB swap, and 49 GiB free on the root filesystem. Docker 29.1.3, Compose 2.40.3, and no failed systemd units in the baseline.
- UFW allows inbound TCP 22, 80 and 443. SSH permits public keys and disables root, password and keyboard-interactive login. Docker publishes only Ollama on loopback; public IPv4 TCP 11434 timed out from the laptop.
- Caddy served the portfolio and its www redirect. Elsewhere is a static HTTPS response. Open WebUI is not deployed.
- Hermes Compose validates. The retained volume contains a custom provider configuration for `qwen3.5:4b` at `http://ollama:11434/v1`. No Hermes container was present. Signal linking and allowlisting remain unverified.
- Only the OS package database backup timer was identified. Application backups and provider snapshots remain unverified.

## Milestone 1 — lightweight Ollama restored

Changed `/home/ubuntu/infrastructure/ollama/compose.yaml` from `OLLAMA_CONTEXT_LENGTH=64000` to `4096`. As requested, stopped Ollama before editing and skipped a separate backup. Validated Compose and restarted via `sudo -n docker compose up -d --no-deps --pull never --no-build ollama`. The image ID, model volume `ollama_ollama_data`, loopback bind, 5 GiB memory and 3 CPU limits were preserved.

The API listed both Qwen models. A cold `qwen3.5:2b` arithmetic prompt returned `56` in 3.74 s, including 3.08 s of load time. The loaded model reported 4096 context. Docker memory was 556 MiB just after restart and 3.23 GiB with the model loaded. The host had 4.1 GiB available after inference. This is a short smoke test, not a sustained performance or Hermes compatibility test.

Rollback: set the Compose context back to the recorded prior value of 64000, validate, then recreate only Ollama with the command above. That restores the earlier configuration and its higher memory demand.

## Open WebUI context troubleshooting

A synthetic direct 2B chat used 13 prompt tokens at 4096, while WebUI reported Ollama context errors on fresh chats. Disabled Builtin Tools via the persisted model default `models.default_metadata.capabilities.builtin_tools=false` and restarted only WebUI. HTTPS health recovered, anonymous model requests still returned 401, and both Qwen models remained available. This default also applies to future models without an override. To undo, re-enable Builtin Tools in WebUI Model Defaults or restore the previous empty metadata object. A signed-in browser retry is pending.

## Recorded WebUI deployment

- **2 — Open WebUI.** v0.14.0 deployed at `/home/ubuntu/infrastructure/open-webui/compose.yaml`, bound to `127.0.0.1:3000`, with the `open-webui_data` volume and existing `ollama_default` network. Loopback `/health` returned true; the container reached both Qwen models. Startup memory sample was 592 MiB. One admin account exists, signup is closed, and Caddy now proxies the public HTTPS route to WebUI. The temporary password gate was removed and its timer stopped. Public health returned OK, anonymous model access returned 401, and the portfolio and www redirect passed. Browser inference and restart persistence remain to be verified. Caddy rollback is the original config saved under `/etc/caddy/webui-bootstrap-87vr9spp/original`; validate and reload after restoring it. To stop WebUI, use `sudo -n docker compose stop open-webui` in its directory, retaining its volume.
