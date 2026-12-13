# 1 · Observable loops

A loop is a reusable set of steps, checks and decisions. A run is one execution of a saved version. Open a run and see the work in the same layout used to design it.

## Build by manipulating the loop

- Add, move, connect and remove steps on screen. Select a step to edit its objective, inputs, tools, skill requirements, acceptance check and executor constraints.
- Draw the success and failure paths. Show where a retry returns and what stops it. Flag missing destinations and unbounded cycles before starting.
- Keep a quiet guidance panel beside the selected step. Explain the specific risk and preview the proposed edit. For example, “The retry repeats the write. Add a duplicate-import check?” Allow edit, apply or dismiss. Advice never edits the loop on its own.
- Keep suggestions attached to their targets. Show proposed, accepted, edited or dismissed, who decided, and any resulting ticket, assignee and check. Distinguish proposed assignments from actual dispatch. Applying a suggestion twice must produce one change.

## Inspect a run

Show the pinned version, last update time, completed steps, **current step or steps**, waiting work and next decision. Use the same view for human and model work. A step waiting for Alex names the action needed to resume.

Select a step to see the assignment reason, eligible alternatives, authorised inputs, tool calls, output, check evidence, time and cost. Preserve failed attempts and branch decisions in order. Record observable facts and concise reasons. Redact secrets and keep private practice answers out of shared records.

Pause before the next dispatch, inspect in-flight work and resume explicitly. Editing a running definition creates a new version. Show which version will run next. After a disconnect, show the last confirmed state and reconcile pending effects before retrying.

**First version:** refresh or reopen to see the latest recorded position on the diagram. **Stretch:** highlight transitions automatically as events arrive, including simultaneous branches.

## Acceptance check

Build Write → Check → Finish, with one permitted return to Write. Accept a suggested check, dismiss another suggestion and run it. Fail Check once. Reopen during the second Write. The diagram identifies Write, attempt two, and the failed check that sent it there. A second failure stops the run. Inspecting the first attempt still shows its original assignment and evidence.
