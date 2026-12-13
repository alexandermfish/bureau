# 3 · Workspace and model selection

## Chat — think it through

Give Chat its own place on phone and desktop. Open directly into conversation, with no project or task required. Use it for everyday questions, exploring ideas and talking through work. A conversation can end with a decision or simply a better question.

For technical topics, answer the question in plain language first. Treat tentative ideas as invitations to discuss. Offer a small example when it helps, and provide code directly when asked. Avoid turning every exchange into a plan or a request for permission.

| What Alex says | What Chat does |
| --- | --- |
| “Maybe we should cache the allowance?” | Explain when a cached reading could mislead us and how long it might stay useful. |
| “Show me what that would look like in Java.” | Show a focused snippet in the conversation. |
| “Implement that in Bureau.” | Offer **Move to work** with the proposed change, target project and relevant context ready to review. |

Keep the conversation available after handoff. Let Alex choose which context goes with the request. Only an explicit handoff enables project work under the workspace’s permissions. Chat itself cannot edit files, run commands or dispatch a loop. Enforce that boundary in the backend.

## From the phone

After login, show the active workspace, machine availability, work waiting for Alex and recently active conversations. Each pending item should say what happened, what decision is needed and what the next action will do. Let Alex inspect evidence, respond, take over or defer, then see the resulting state. Preserve context across phone and desktop within the same workspace.

For example, a check fails while Alex is away from the desk. On the phone Alex opens the failure, reviews the evidence, asks for a correction and sees whether the rerun passed. The phone shows the execution machine throughout. This flow must work on a narrow screen without opening a terminal or navigating a full loop diagram.

Support chat, files, tools, PDFs and occasional image generation. Let Alex promote a request into an editable loop and return to its run from the conversation.

## Visual stretch goal

Alex’s references are *ZERO PARADES* and *Disco Elysium*. Explore an original Bureau interface with painterly artwork, expressive typography and a strong sense of place. Start with the rhythm of reading a conversation and choosing what to do next.

For example, “You take this one?” could appear as a brief interjection in the transcript. Give it a distinctive illustrated margin mark and set the three replies as generous, tappable lines beneath it. After a choice, fold the exchange into the history so the work continues where the reader left off.

Judge a concept on a phone with a long conversation, a code sample and a pending decision. The art should help the eye find the decision while keeping the text easy to read. These are directions to explore once the basic workflow works.

## Where work lives

| | Personal workspace | Occupational workspace |
| --- | --- | --- |
| Authoritative records and checkout | Can live on the VPS | Stay on the local work machine |
| Execution | Can continue while the laptop is asleep | Requires the work machine and its local service to be live |
| Phone access | Sign in to the hosted workspace | Work content and commands require an approved, authenticated live connection to the local service |
| Machine unavailable | Show last confirmed state | Show offline status, last contact and any approved synced summaries. Disable work actions. |

Keep workspace credentials, model access, memory and history separate. The occupational service must enforce its own permissions and provider policy. The personal Codex connection is specific to the personal workspace. Choose the work connection method and approved model providers before enabling remote access.

If the work machine disconnects mid-action, show the last confirmed state as stale. On reconnect, ask the local service what happened before offering a retry. Never queue work in the cloud for automatic execution or move it to the VPS.

## Later — how am I doing?

Record progress locally with enough evidence to explain each measure. Show personal practice separately from delegated outcomes. For example, a model passing a check can close a ticket. Only an independent demonstration contributes to the learner’s rank.

Proposed measures include independent passes out of attempts, assisted completions, recurring failed checks and reviews due. Show the time window and sample size. Let Alex inspect the underlying examples on the machine that owns them.

**Occupational sync is optional and metadata only.** Start with an empty allowlist. Possible fields for review include last contact, weekly counts of independent and assisted attempts, and total reviews due. Compute aggregates locally. Preview the exact outgoing fields before enabling sync. Keep repository names, paths, code, diffs, conversations, tasks, identifiers linking back to work, logs, evidence and free text local. Apply the same limits to telemetry and error reports.

## Acceptance checks

1. Put the personal laptop to sleep. From a phone, complete a VPS-backed action and inspect the result.
2. Disconnect the work machine. The phone shows stale status and cannot submit work. Reconnect and confirm no action ran automatically.
3. Put a unique phrase in a work ticket, file and error message. Inspect the complete sync payload and cloud records. Only approved fields may appear. With sync disabled, there should be no uploads.
4. Once progress tracking exists, complete one task independently and delegate another. Both count toward completed work. Only the independent demonstration can affect rank.

## Available models

See [Know how much Codex allowance remains](codex-allowance.md) for the proposed account-level measurement alongside individual turn records.

Start with the options Alex can legitimately access through the existing ChatGPT account. Verify the supported integration and included usage before connecting it. Bureau login and provider authorisation are separate decisions. Show unsupported capabilities as unavailable. Paid API use needs separate approval.

Keep a configurable catalogue across providers. Record capabilities, limits, availability, allowed data, pricing, allowances and observed outcomes. Exclude Qwen. Leave model choices and fallback chains unset in templates and tickets.

## Turn repeatable skills into API endpoints

When an agent repeatedly follows the same procedure, identify the part that can run reliably as code. Define its inputs, expected result and failure cases from real examples. Reuse an existing tool where possible. Otherwise write a small script or function and test it against those examples before making it available for direct use.

Every skill converted to code gets its own versioned Bureau API endpoint with typed inputs, structured results, documented errors and workspace authorisation. The phone, CLI and loops invoke the same endpoint. An existing tool or external service can supply the implementation. Keep occupational endpoints on the local machine. Account for any external API charges separately from model tokens.

For example, a proposed `POST /api/v1/skills/junit-failures` could accept a JUnit report and return structured failed checks. Show the endpoint, version, outcome and model usage. A person or model can still investigate why a check failed.

**Acceptance check:** invoke the endpoint with a known report and model access disabled. Verify the expected failed checks and zero model calls across selection, execution and validation. Reject unauthorised requests. A malformed report must produce a visible error without silently escalating to a model.

## Choose at dispatch

1. Check permissions and offer a [practice choice](practice.md) when appropriate. For delegated work, first check for a skill endpoint that covers the input. Invoke it directly when it matches. Apply model selection to the remaining work.
2. Derive requirements from the task, context size, tools, modality, verification quality and consequences of failure. Exclude options that cannot meet them or violate policy.
3. Estimate success from comparable attempts and task characteristics. Show assumptions for sparse evidence. Among options meeting the required confidence and budget, minimise expected total completion cost, including checks, retries and recovery.
4. Show candidates, exclusions, estimates and the reason for the recommendation before dispatch. Distinguish included usage, metered prices and unknowns. If uncertainty prevents a defensible choice, surface the decision to Alex. Hold work if no authorised option qualifies.
5. Record the actual model and outcome. After failure, use the failed check and remaining budget to reassess all candidates within the loop limits. Count paid failures once. Keep estimates separate from actual charges.

## Acceptance check

Use synthetic candidates. A costs 2p per attempt with a 40% chance of needing 30p of recovery. B costs 10p with a 5% chance of the same recovery. Both meet the fixture’s confidence requirement. Show 14p versus 11.5p and choose B. Reduce A’s recovery probability to 10% and verify it wins at 5p without editing the ticket. Remove a required tool from A and show why it drops out. With all options ineligible, dispatch nothing.

## Later — personal repositories on the VPS

Connect Alex’s Git hosting account through the Bureau frontend. Let Alex choose a repository, create or reopen its checkout on the VPS and associate it with a Bureau project. Show the remote, branch and working tree status before acting. Keep provider credentials out of chat and model context. Decide the Git host, authorisation flow and write permissions before connecting an account.

*Later idea — give the player a limited Bureau budget to allocate among agents. An assignment can fall short. Over time, unlock performance metrics that help the player make a better call next time.*
