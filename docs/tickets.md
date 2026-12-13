# Earlier tickets · Everyday chat and observability

See [Bureau](bureau.md) for the current CLI lab. These checks describe the chat foundation.

Start each ticket with a failing behaviour test. Keep the smallest readable implementation that passes it. Review names, responsibilities, failure paths and the resulting CLI output. Remove speculative layers and duplicated policy before closing the ticket.

**Goal:** use curl to find and resume a conversation through Bureau’s authenticated local API. Use the existing Spring Boot service and a simulated model for acceptance. All three tickets should require zero paid model calls and no new hosted services.

### Find the right conversation (B07 · small)

Add an authenticated summary query and use it for interactive `/list`. Derive a short label from the first user message locally. Order by last completed turn, with a stable fallback for empty chats. Keep the existing ID-only API and CLI command for scripts. Reuse message order and store last activity on append if needed.

**Pass when** two similarly named threads can be distinguished and reopened after restart. Replying to the older thread moves it to the top. Empty threads have a label. Another account’s threads stay hidden. Listing makes zero model calls.

### Prevent overlapping sends and limit prompt size (B08 · small–medium)

For the single local server, allow one in-flight turn per conversation. Reject overlapping sends before starting Codex. Cap the UTF-8 size of the complete provider input with a configurable limit. If it exceeds the limit, explain how to start a fresh thread and preserve the full transcript. Avoid automatic retries and silent truncation.

**Pass when** a blocking test double sees one call for two overlapping sends to the same chat. A different chat can continue. A failed turn releases the guard. An over-limit request makes zero calls and saves nothing. Test the exact boundary with multibyte text. This limits input size, not monetary spend.

### Resume a conversation through the HTTP API (B09 · small)

Document and verify the existing loopback endpoints with curl. Return actionable errors for overlapping or oversized requests. Defer frontend work.

**Pass when** an authenticated caller can create, send, list recent threads, restart, retrieve and continue the same thread. Verify 401 without credentials, 409 during a turn and 413 over the size limit.

## Turn observability

### Know what happened on every turn (B10)

Record the reported model, start time, elapsed provider time, available token usage, outcome and safe error for each finished provider attempt. Expose the ordered history at authenticated `GET /api/v1/chats/{id}/turns`.

**Acceptance:** after restart, the owner can inspect successes and failures. Successful turns link to saved message pairs. Failures leave the transcript intact. Unknown usage stays null. Never return prompts, replies or raw provider diagnostics from this endpoint.
