# Bureau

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

Type a message to start a conversation. Use `/new` to start another, `/list` to see IDs, `/open ID` to read and continue one, and `/quit` to exit the client. Bring the server to the foreground with `fg` and stop it with Ctrl+C. Restart with `make serve &` and open the same ID.

For scripts, use `./bureau whoami`, `./bureau new`, `./bureau chats`, `./bureau say ID "message"` and `./bureau history ID`. Prefer interactive mode for private messages because command arguments can appear in shell history.

## Data and provider

The backend listens on 127.0.0.1:8765. Each turn sends the entire selected thread to the local Codex CLI over stdin for processing by OpenAI. This uses ChatGPT’s Codex allowance. Bureau runs an ephemeral, read-only session in a temporary directory with shell tools, apps, plugins and web search disabled. A failed provider call returns HTTP 502. Check `codex login status` and the CLI version (tested with 0.177.4). Reopen the thread after a conflict or timeout to check what was saved.

SQLite stores completed turns in plain text in `.bureau/bureau.db`. Keep that file when clearing build caches. Set `DB=/path/to/other.db` on make commands to switch stores. Stop the service before copying the database for backup or restoration.

Maven generates jOOQ tables from [db/schema.sql](db/schema.sql) in an in-memory SQLite database. Startup creates missing tables. Existing column changes need a separate migration. Run `make test` for the Java suite with simulated model replies.

## Earlier loop prototype

To load the optional [recordings](demo.json), run `make import FILE=demo.json`, then query `./bureau runs` or `./bureau run retry`. The importer pins a loop version and recommendation per run. Replaying identical data is safe. Conflicting IDs reject the entire batch.

See the [product specs](docs/bureau.md), [tickets](docs/tickets.md) and [status](STATUS.md).
