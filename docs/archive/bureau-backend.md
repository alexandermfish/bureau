> Historical design, superseded by the [Bureau specs](../bureau.md).

# Bureau · product specification

Bureau helps a person running several projects answer three questions: **What needs me now? What can I delegate? What evidence would tell me the work is done?** The first deliverable is a Java backend with a versioned HTTP API. A CLI, desktop project tabs and a phone web portal can all use that contract. The first milestone is complete when the workflow below passes over HTTP.

## From a spec to the next decision

1. Select a workspace, project and target release. A client reads the selected local spec, including saved uncommitted edits, and sends its content and logical source label. Bureau records a digest and resolves the version to source sections. An ambiguous version produces a question for the author.
2. Draft a plan with an outcome, dependency order, references to requirements, gaps in existing evidence and decisions that would change the work. A local context resolver can suggest files, symbols and tests with a revision and a reason. The author can correct those references. Only relevant, permitted excerpts travel with a request.
3. Propose tickets with a small deliverable, a named human or executor, a reproducible acceptance check and a suggested model role. Include audit or test work where it can be assigned independently. A check counts as passed when evidence matches the criterion and revision. Estimates include assumptions, duration and cost ranges when known.
4. Review, split, edit, defer or accept the proposals. Persist the accepted plan and tickets together. Repeat imports preserve manual edits, surface changed criteria and mark affected evidence stale. Starting execution requires its own authority.
5. Return the next ready ticket and the highest-priority human decision, each with its reason. Across projects, put decisions blocking other work ahead of routine progress. Show last observed progress and its timestamp for a partially completed run.

**Acceptance fixture.** Viceroy 0.2 requires single-use pairing and requires enforcement to stay off after pairing. Evidence already covers the second requirement. Draft one ticket for atomic redemption and link the existing evidence for the other. The acceptance check races two redemption attempts and expects exactly one success. Reimport the spec after editing the ticket title. The title survives, the board has one redemption ticket, and the preview has incurred zero model calls.

## Who can see and do what

An account identifies a person. A bearer token selects that account and one workspace. Each project has its own membership and role. The service checks current membership on every operation, including dashboard totals, exports and retries. A credential used for a company model provider is a separate secret held by the executing profile.

The **Executive** view covers shared plans, tickets, costs and pending decisions. The **Learner** view belongs to one account. A protected operation can require a fresh, unassisted demonstration against a versioned rubric. When review is due, offer a guide, a new challenge, or a manual step. Completing a ticket does not establish personal mastery. Recheck permission and mastery at execution. Optional learning suggestions explain why the step is worth doing by hand.

## Storage and execution

| Choice | Authority and retention |
| --- | --- |
| Local | The Java service and its database run on the workstation. Each workspace has enrolled project roots. The client supplies selected content to the API. |
| Private cloud | The same API retains permitted project records on the private host. Persisting source requires workspace policy. A transient preview, when permitted, returns its result without retaining input or derived content in storage, queues, logs or caches. |
| Company profile | Local by default. Use only approved providers and keys. An optional paired phone connection can later relay encrypted live controls. Company tickets, specs and task-linked metrics stay local. Only expressly allowed generic presence or learning metadata may persist at the relay. |

Each workspace has one authoritative store. The first deployment uses SQLite on local disk. A hosted deployment must meet the same isolation and retention tests. The API host needs no source checkout or project build dependencies.

## Orchestration and dashboard

Runs identify the ticket, immutable loop version, actor and execution target. Each attempt records its state, actual model, timestamps, observed result and evidence. Retries create distinct attempts. Redelivery reuses a stable event or usage identifier. Report blocked work, the responsible person, last activity, elapsed time and the checks still outstanding. A runner recovering after a disconnect reconciles uncertain side effects before retrying.

The database supplies dashboard metrics for visible projects. Keep pre-run estimate ranges, provider-reported charges, tariff-derived costs and missing prices distinguishable. Sum known charges once per logical call and currency, including paid failures. A later bill replaces the rated amount. Show unknown calls alongside the known subtotal. Concurrent workers can accumulate more worker time than elapsed time.

Users author bounded loops as Java domain objects through the API. Bureau JSON v1 is the portable representation of an immutable definition. It carries named steps, executor roles, bindings, checks, branches and limits. A run pins one version. Import validates the definition and resolves local bindings before execution. Exports omit secrets, private answers, run logs and approval receipts. A future Loop Builder edits these same objects.

A later desktop runner owns worktrees and loads versioned directives only when a step needs them. Record which directives actually reached each model. Planning, execution and review may use different approved providers. Surface model, cost and duration assumptions before authorizing a run. Prune only Bureau-created, clean worktrees whose changes are verified preserved. Future phone handoff, calendar suggestions and cross-project scheduling build on this backend.

## Allocation and verification

| Order | Deliverable | Evidence required | Suggested assignment |
| --- | --- | --- | --- |
| 1 | Authenticated Java service and project records | Two accounts share one project and each owns a private project. Lists, direct reads and totals respect grants. A revoked token fails. | Implementation model for HTTP and persistence, independent reasoning model for access review |
| 2 | Release selection and draft plan | Viceroy fixture produces the expected sources, one missing ticket and one linked check. An ambiguous heading asks for scope. | Reasoning model drafts decomposition, implementation model ports the fixture into an HTTP test |
| 3 | Board acceptance and retrieval | Restart preserves edits. Replay produces one receipt. Concurrent stale edits cannot overwrite the board. | Implementation model, independent transaction review |
| 4 | Orchestration records and dashboard | Replay a usage event, bill a failed retry and ingest an unpriced call. Known subtotal and unknown count survive restart. | Implementation model plus independent accounting review |
| 5 | Versioned loop authoring | Export, reimport and compare branches and limits. Reject an unknown step target. Editing creates a version and leaves a previous run reproducible. | Implementation model for codec, reasoning model for branch validation |
| 6 | Personal learning and local execution | Only the account passing a fresh challenge can delegate the protected step. Expiry blocks it again. | Reasoning model for rubric and permission design, human validates exercise |

**Alex’s task:** update personal project and hostname records from Elsewhere to Bureau. The planned portal hostname is `bureau.alexander.fish`.

The [HTTP contract](../bureau-api.json) defines client behavior. The [early relational schema](../bureau-schema.sql) defines the persistence baseline. All three describe planned behavior.
