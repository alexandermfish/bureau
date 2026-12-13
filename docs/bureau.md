# Bureau

Bureau is a workspace for getting work done from a computer or phone. Open it to see what needs you, take the next action and check what happened. Over time, see which work you can do independently and where you still need practice.

**Next usability milestone:** from a phone, sign in, resume a conversation, act on one pending item and verify the result after reopening Bureau. Always show the active workspace and where the work will run. Personal projects can run on the VPS. Occupational projects require the local work machine to be online. Only explicitly approved metadata can sync from that machine to Bureau’s cloud.

| Priority | Mini-spec | Question the interface must answer |
| --- | --- | --- |
| 1 | [Observable loops](loops.md) | What did Bureau suggest, who got the work, where is it now, and what can I change? |
| 2 | [“You take this one”](practice.md) | Why is this worth trying myself right now, and how can I hand it back? |
| 3 | [Workspace and model selection](workspace.md) | What can I do from here, where will it run and what progress am I making? |

## Later loop demonstration

Alex turns “make this import safe to retry” into a loop. A sidebar suggests testing the same import twice. Alex accepts the suggestion and sees the check appear in the loop. Bureau spots a chance to practise SQL uniqueness constraints and asks Alex to choose the key before showing the solution.

Alex writes the constraint and runs the check. The ticket records the result. On another day, Alex taps “Delegate this time” and carries on. Initially the prompt appears occasionally by pseudorandom selection. Personalised timing and learning metrics come later.

Demonstrate that sequence in a working UI with a repeatable fixture. Label simulated execution and prices. Include a failed check, a retry and a reload during the human handoff. A reviewer should be able to reconstruct the decisions from the screen alone.

## Earlier design work

The [mockup](mockups/bureau-interface.html), [HTTP draft](bureau-api.json) and [SQLite draft](bureau-schema.sql) are references. Reuse project isolation, versioned definitions, evidence and usage records. The drafts still need suggestion history, skill-based assignment decisions and review submissions. Validate the interaction before expanding the API or building a release planner. The [previous spec](archive/bureau-backend.md) preserves the planning fixture, storage policies and earlier implementation sequence.
