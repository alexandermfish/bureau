# Bureau

[DevOps ledger](docs/devops.md) · [Why Docker](docs/devops.md#why-we-use-docker) · [Service checks](docs/devops.md#read-only-checks) · [Changes and rollback](docs/devops.md#changes-and-rollback)

**Use the CLI as the lab.** Try one behaviour at a time through the authenticated API. Start with [chat](#start-a-conversation) or [inspect activity](#inspect-activity). See [what works today](docs/bureau.md).

A local Java 25 chat workspace. Spring Boot serves a loopback API, Spring Security checks the Bureau token, and jOOQ stores conversations in SQLite. The Java CLI talks to that API.

## Start a conversation

Use JDK 25 on PATH or set JAVA_HOME. On Alex’s ThinkPad, use `export JAVA_HOME=/opt/rustrover/jbr`. Make downloads checksum-verified Maven using curl, sha512sum and tar. Run these commands in one shell.

```sh
make test
codex login status
export BUREAU_TOKEN="$(openssl rand -hex 24)"
make serve &
```

The Codex CLI must be signed in with ChatGPT. If needed, use `codex login` on the server machine. Wait for Tomcat to report port 8765, then run `./bureau login`. The CLI uses BUREAU_TOKEN or prompts for it privately. This local version maps a single valid token to Alex. A new token on the next server start still accesses Alex’s stored history.

Type a message to start a conversation. Use `/new` to start another, `/list` to see labels and IDs, `/open ID` to read and continue one, and `/quit` to exit the client. Bring the server to the foreground with `fg` and stop it with Ctrl+C. Restart with `make serve &` and open the same ID.

## Query the API with curl

Use the same shell as the server. Sending a message uses the signed-in Codex account. Listing and reading conversations run locally.

```sh
api=http://127.0.0.1:8765/api/v1
auth="Authorization: Bearer $BUREAU_TOKEN"
curl -fsS -H "$auth" "$api/chats/recent"
id=$(curl -fsS -H "$auth" -X POST "$api/chats")
curl -sS -H "$auth" --json '{"content":"Hello"}' "$api/chats/$id"
curl -fsS -H "$auth" "$api/chats/$id"
```

Reuse the same ID to continue. The recent list uses the first user message as its label and the last completed turn for sorting. Threads predating activity tracking fall back to creation time. GET `/api/v1/chats` still returns IDs only.

HTTP 409 means the thread is busy or changed. Read its history before resending. HTTP 413 means the complete UTF-8 prompt sent to Codex exceeds the limit (65,536 bytes by default, configurable with `BUREAU_MAX_INPUT_BYTES`). Shorten the message or start a new chat. Bureau preserves the transcript and does not retry automatically.

For scripts, use `./bureau whoami`, `./bureau new`, `./bureau chats`, `./bureau say ID "message"` and `./bureau history ID`. Prefer interactive mode for private messages because command arguments can appear in shell history.

## Inspect a conversation’s turns

Using the shell variables above, request the signed-in account’s turn history in recording order.

```sh
curl -fsS -H "$auth" "$api/chats/$id/turns"
```

Each record has an ID, UTC start time, elapsed provider time in milliseconds, model, usage, outcome and error. A completed turn’s `messagePosition` points to its user message in the zero-based transcript. Failed attempts have no message position. Errors use safe codes such as `timeout`, `provider_exit`, `provider_io`, `empty_reply`, `interrupted` and `stale_turn`.

The adapter reads the Codex CLI 0.177.4 session header, reroute notices and final usage line in memory. `uncachedInputAndOutputTokens` is the CLI’s combined uncached input plus output count. Cached input is excluded. Missing model or usage is null. Output formatting can vary across CLI releases. The history excludes rejected requests, unfinished processes and turns from before recording was added.

## Data and provider

The backend listens on 127.0.0.1:8765. Each turn sends the entire selected thread to the local Codex CLI over stdin for processing by OpenAI. This uses ChatGPT’s Codex allowance. Bureau runs an ephemeral, read-only session in a temporary directory with shell tools, apps, plugins and web search disabled. A failed provider call returns HTTP 502. Check `codex login status` and the CLI version (tested with 0.177.4). Reopen the thread after a conflict or timeout to check what was saved.

SQLite stores completed turns in plain text in `.bureau/bureau.db`. Keep that file when clearing build caches. Set `DB=/path/to/other.db` on make commands to switch stores. Stop the service before copying the database for backup or restoration.

Maven generates jOOQ tables from [db/schema.sql](db/schema.sql) in an in-memory SQLite database. Startup creates missing tables. Existing column changes need a separate migration. Run `make test` for the Java suite with simulated model replies.

## Inspect activity

Run `curl -fsS -H "$auth" "$api/activity"` with the variables above. This returns your running and recent chat requests. Polling costs no model calls. The list clears on restart. Use turn history for saved outcomes.

For a separate lab session, follow the [private token setup](tools/README.md#credentials) and [local startup instructions](tools/README.md#local-use). The Node 24 terminal reads `~/.config/bureau/bureau.token`. Start one server with that same file, then run this in a second shell from the repository root.

```sh
node tools/cli.ts
```

Type `r` to refresh activity and `p` to inspect the HTTP response. An empty list is normal before the first chat. With a configured provider, `c hello` sends a message and `i` shows the response.

See [earlier chat checks](docs/tickets.md) and [status](STATUS.md).
