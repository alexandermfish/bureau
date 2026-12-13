# Shared handoff · read only

Start from the same working snapshot including `src/bureau/ModelReply.java` and these briefs. Each thread owns only its named Java files in package `bureau`. Leave shared code, migrations, build files and docs for integration. No new providers, paid calls, execution, UI or infrastructure.

| Authenticated local API | Input | Result |
| --- | --- | --- |
| POST `/api/v1/planning/advise` | [Idea](examples/idea.json) | [Editable proposal](examples/proposal.json) |
| POST `/api/v1/planning/allocate` | Reviewed `tickets` array plus [candidates](examples/candidates.json) | [Recommendations](examples/advice.json) |
| GET `/api/v1/activity` | Current user | Running and recent requests, newest first |

Alex explicitly forwards only selected tickets. Each stands on its own with a title, scope, acceptance check and required capabilities. Keep IDs stable within a proposal. Include prerequisites when submitting dependent tickets. No hidden chat history, automatic chaining or stored drafts.

**Skill matching.** A ticket may specify `skillId`. A candidate such as `{"id":"render-api","skillId":"markdown.render"}` represents an authorised endpoint for that exact operation. Only a matching `skillId` qualifies. Other candidates use the model evidence fields in the example.

**Provider boundary.** Use the injected `ChatModel` for reasoning. Keep provider commands, credentials, model names and usage parsing out of planning policy. The execution choice is data. Candidate IDs are opaque and may represent different providers. Report actual model and usage only when known. A recommendation never counts as a call.

**Checks.** Start with a failing JUnit test on Java 25. Use `TestServer`, a temporary database and fake models. Missing auth returns 401, malformed input 400, broken references 422. Run `make test` at handoff, serially if sharing a checkout. Return changed files, checks, one curl example and any gaps.

## Integration check

With a simulated server, block the reasoning reply and poll activity from a second terminal. Release it, review the proposal and save it locally. To submit just the formatter, run the following against the local test server with a throwaway token.

```sh
jq -s '{tickets: [.[0].tickets[0]], candidates: .[1].candidates}' proposal.json docs/planning/examples/candidates.json |
  curl -fsS -H "Authorization: Bearer $BUREAU_TOKEN" --json @- "$base/api/v1/planning/allocate"
```

Change candidate risk and resubmit. Expect a different recommendation, one reasoning call in total and zero execution calls. The omitted ticket must stay omitted.
