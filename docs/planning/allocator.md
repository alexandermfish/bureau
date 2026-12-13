# The Allocator · Decide who should take a ticket

> Implement only the Allocator brief in docs/planning/allocator.md. Follow docs/planning/contract.md. Use synthetic evidence and make zero model calls.

Own `src/bureau/Allocator*.java` and `tests/AllocatorTest.java`.

Return one suggestion per submitted ticket, preserving order, title and ID. Alex can always take it personally. Prefer an exact, authorised deterministic skill match ahead of models. Never infer a match from a similar title. Otherwise require all capabilities and compare expected pence using attempt cost + failure risk × recovery cost.

Show the alternatives and why an option lost. For missing comparable evidence, a tie or no suitable option, leave the selection empty and explain the decision Alex must make. Reject duplicate IDs, negative costs and invalid probabilities. A fallback is advice only.

**Prove it.** With the [example evidence](examples/candidates.json), the formatter costs 5p versus 11.5p. Raise its cheaper candidate’s failure risk to 0.40 and it costs 14p. The other candidate now wins. Renaming providers or changing array order must preserve the decision on merit. A ticket with an exact skill ID matching an authorised skill candidate uses that skill. No dispatch.

Keep “I’ll take this one” available even when delegation is cheap. Practice scheduling, ranks, live price discovery and budget mechanics are deferred.
