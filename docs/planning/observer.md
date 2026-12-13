# The Observer · See work before it finishes

> Implement only the Observer brief in docs/planning/observer.md. Follow docs/planning/contract.md. Demonstrate live progress using a blocked fake chat request.

Own `src/bureau/Activity*.java` and `tests/ActivityTest.java`.

Expose a small, bounded in-memory view of the signed-in user's requests. Track chat submissions and the two planning POST routes at the authenticated HTTP boundary. Use the existing chat route to prove the feature independently. No dependency on sibling controllers.

Show a request ID, action, start time, state and elapsed time. While the model is blocked, a second curl request must see the action running. On completion show success or a safe failure and where to inspect the result. For chat, link to the existing conversation and turn history for actual model and usage. For planning, identify the action as drafting or recommending and direct the caller to its response. Never represent a suggested executor as running.

**Prove it.** Use a latch, no sleeps. Check running, success and failure, including cleanup after exceptions. Keep active work visible when recent results roll off. Exclude polling itself, unauthenticated requests, prompts, replies, bearer tokens and raw errors. No fabricated percentages or internal reasoning. Restart clears activity. Durable history and live loop steps are later work.
