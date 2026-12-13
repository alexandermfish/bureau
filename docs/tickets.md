# Phase 1 · Everyday chat

Start each ticket with a failing behaviour test. Keep the smallest readable implementation that passes it. Review names, responsibilities, failure paths and the resulting CLI output. Remove speculative layers and duplicated policy before closing the ticket.

**Goal:** reopen Bureau on a phone-sized screen, find the right conversation and carry on safely. Use the existing local Spring Boot service and a simulated model for acceptance. All three tickets should require zero paid model calls and no new hosted services.

### B07 · Find the right conversation (small)

Add an authenticated summary query and use it for interactive `/list`. Derive a short label from the first user message locally. Order by last completed turn, with a stable fallback for empty chats. Keep the existing ID-only API and CLI command for scripts. Reuse message order and store last activity on append if needed.

**Pass when** two similarly named threads can be distinguished and reopened after restart. Replying to the older thread moves it to the top. Empty threads have a label. Another account’s threads stay hidden. Listing makes zero model calls.

### B08 · Bound the cost of sending a message (small–medium)

For the single local server, allow one in-flight turn per conversation. Reject overlapping sends before starting Codex. Cap the UTF-8 size of the complete provider input with a configurable limit. If it exceeds the limit, explain how to start a fresh thread and preserve the full transcript. Avoid automatic retries and silent truncation.

**Pass when** a blocking test double sees one call for two overlapping sends to the same chat. A different chat can continue. A failed turn releases the guard. An over-limit request makes zero calls and saves nothing. Test the exact boundary with multibyte text. This limits input size, not monetary spend.

### B09 · Carry on from a narrow screen (medium)

Serve one responsive page from Spring Boot. Reuse B07, B08 and the existing chat API. Allow the static page to load before login, keep the bearer token in memory and require authentication for all data. Show recent chats, open or create a thread, send a message and show pending, failure and success states. Render messages as plain text. Keep the server on loopback for this milestone.

**Pass when** at 390 px wide, a user can sign in, find a thread, send, reload, sign back in and resume without copying an ID or scrolling sideways. On rejection, keep the draft. Check with a fake provider. Remote phone connectivity, artwork and a frontend build system are outside this ticket.

## Earlier work · Loop prototype

| Ticket | Deliverable | Acceptance |
| --- | --- | --- |
| B01 | Inspect a recorded loop via HTTP and CLI | List runs, open a retry, recover the accepted suggestion, failed evidence and current step. Reject bad credentials and unknown IDs. |
| B02 | Explain a human handoff | At the review boundary or below rank, suggest a learner attempt before pricing models. Show the skill and reason. |
| B03 | Compare eligible options | Change failure risk and see the recommendation switch. Exclude missing capabilities and hold when none qualify. |
| B04 | Store immutable recordings in SQLite | Reopen a database without its source JSON. Recover the ticket, pinned steps, attempts and decision. Reimport once without duplicates and reject conflicting batches atomically. |

Use synthetic inputs and a fixed observation date. These tickets cover read-only inspection and recommendations. Dispatch, scheduling reviews and recording new attempts require later tickets.

## Workspace milestone

- **B05 — Local login.** Start Spring Boot on loopback. Accept the configured bearer token as Alex, reject invalid tokens and preserve authenticated access to prior recordings.
- **B06 — Persistent chat.** Send a message through the signed-in Codex CLI, restart and continue by conversation ID. Save each completed turn atomically. A failed or stale response must leave the previous transcript intact.
