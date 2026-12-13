# Bureau — current project scope

Whenever referring to a ticket in conversation, notes, code reviews or the UI, lead with a descriptive title that explains the work. An ID may follow in parentheses. Never use a bare ID or ID range as shorthand.

Use Java for backend code and tests. Avoid Python throughout this project, including one-off editing and verification scripts. Prefer direct patches for edits.

**Turn repeatable skills into API endpoints.** Every skill Bureau converts to code must have its own typed, authenticated, versioned Bureau API endpoint. Implement it with a tested function, script or existing tool. Route recognised requests directly to the endpoint before model selection. Supported cases must use zero model tokens for routing, execution and verification. Enforce workspace permissions and make the result visible. See [the workspace directive](docs/workspace.md#turn-repeatable-skills-into-api-endpoints).

For each ticket, define a small observable outcome and write a failing Java test first. Use Java 25 LTS and JUnit for the backend. Prefer plain, readable code with domain names, focused methods and explicit failure handling. Keep policy in the backend. Remove unused abstractions and duplicate rules. Batch routine verification every four work turns and at handoff. Use curl for API checks and a simulated provider for chat tests.

Use the [chat CLI lab](docs/bureau.md) to develop one observable behaviour at a time. Implement only the named brief. Respect file ownership. For work on the earlier planning experiment, follow its [shared contract](docs/planning/contract.md). Report results in the thread for integration. Keep reasoning and execution independently replaceable. Never hard-code provider preferences or default models. Defer execution, UI, infrastructure, new providers, loops and practice scheduling.

Before any infrastructure work, read the [historical VPS brief and mandatory operating rules](docs/archive/vps-brief.md). Its milestone lists do not authorise work. Apply its communication, approval, security, backup and verification rules to infrastructure tasks. Use local files for product work. Check [status](STATUS.md) before any separately requested infrastructure change.

Keep the [DevOps ledger](docs/devops.md) current at infrastructure handoff. Explain new or changed operations, their rationale and trade-offs, where they run, how to verify them and how to roll them back. Add dated decisions and incidents with links to the redacted changelog. Preserve what earlier decisions taught us.
