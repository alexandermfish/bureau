# The Adviser · Turn an idea into work worth doing

> Implement only the Adviser brief in docs/planning/adviser.md. Follow docs/planning/contract.md. Stop at an editable proposal.

Own `src/bureau/Adviser*.java` and `tests/AdviserTest.java`.

On explicit request, draft a short outcome and explain the simplest viable approach. Use only the supplied context. If an existing solution suffices, explain how to use it and return no tickets. If a decision blocks the plan, ask the smallest useful question and return no tickets. Otherwise propose independently checkable pieces with meaningful titles. No generic scaffolding.

Use at most one injected reasoning call with a UTF-8 prompt. Validate input and the configured byte limit before calling. Reject invalid drafts, including missing checks or cyclic dependencies, with a safe 502. Never retry. Keep execution choices out of the proposal.

**Prove it.** Test a blocked idea, a solved idea and the [export example](examples/proposal.json) with simulated replies. Swap the fake model identity and verify the same proposal can be forwarded unchanged. Check the prompt includes the user's constraints. Fake replies verify the contract only. Review planning quality separately.
