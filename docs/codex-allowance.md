# Know how much Codex allowance remains

**Proposed.** Answer “How much of my five-hour allowance is left, and when does it reset?” from curl, without starting a model turn.

## Two measurements

- **Conversation:** keep [turn history](../README.md#inspect-a-conversations-turns) for the reported model, duration, outcome and available token count.
- **Account:** expose authenticated `GET /api/v1/providers/codex/limits`. Return the latest observation for the signed-in account. Example response using fixture values:

```json
{
  "windowMinutes": 300,
  "remainingPercent": 81,
  "resetsAt": "2026-12-13T13:20:13Z",
  "observedAt": "2026-12-13T08:56:04Z",
  "stale": false
}
```

Use the local Codex app server over stdio. Call `account/rateLimits/read`, select the `codex` bucket and match either window by duration. Compute `100 - usedPercent`. Keep absent fields unknown. Never infer quota from tokens. [OpenAI protocol](https://learn.chatgpt.com/docs/app-server)

## Sampling and interpretation

Share one refresh per account. Reuse a reading for up to 60 seconds or until reset, whichever comes first. Sample at the start of active chat and refresh after completed or failed attempts when due. Keep sampling off the chat response path. No idle polling. Persist only normalised readings in local SQLite, scoped to the Bureau user and provider account.

On failure, mark the last same-account reading stale and retain its timestamp. After reset or without a usable reading, return unknown. A quota lookup failure must never block chat or trigger a paid fallback.

Compare observations only within the same account, bucket and reset window. A move from 81% to 78% means the **account used three percentage points during that interval**. Other clients share the allowance and rounding can hide small changes. Never charge the difference to an individual turn. Defer routing decisions until the observations prove useful.

## Later — frontend

The phone and desktop interfaces can reuse the same authenticated endpoint. Show “81% left · resets 13:20” in local time near the model selector. On tap, show the five-hour window, last refresh and shared-account scope. Label stale readings, display unknown as unavailable and offer a refresh through Bureau. Keep Codex credentials on the backend.

## Acceptance

Use a fake app server. Verify zero inference calls, one refresh for concurrent reads, correct selection when the five-hour window is secondary, stale and missing data, reset rollover and account isolation. Confirm an unavailable quota service leaves chat and turn recording operational.
