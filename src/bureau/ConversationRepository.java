package bureau;

import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.jooq.DSLContext;
import org.springframework.stereotype.Repository;

import static bureau.tables.Tables.*;
import static org.jooq.impl.DSL.coalesce;

record Message(String role, String content) {}
record ChatSummary(String id, String label, String lastActivity) {}
record Turn(int id, Integer messagePosition, String startedAt, long durationMs, String model,
            Long uncachedInputAndOutputTokens, String outcome, String error) {}

@Repository
class ConversationRepository {
    private final DSLContext db;

    ConversationRepository(DSLContext db) {
        this.db = db;
    }

    String create(String owner) {
        String id = UUID.randomUUID().toString();
        db.transaction(config -> {
            var tx = config.dsl();
            tx.insertInto(ACCOUNT).set(ACCOUNT.ID, owner).onConflictDoNothing().execute();
            tx.insertInto(CONVERSATION)
                .set(CONVERSATION.ID, id)
                .set(CONVERSATION.OWNER, owner)
                .set(CONVERSATION.CREATED_AT, Instant.now().toString())
                .execute();
        });
        return id;
    }

    List<String> list(String owner) {
        return db.select(CONVERSATION.ID).from(CONVERSATION)
            .where(CONVERSATION.OWNER.eq(owner))
            .orderBy(CONVERSATION.CREATED_AT.desc()).fetch(CONVERSATION.ID);
    }

    List<ChatSummary> recent(String owner) {
        var activity = coalesce(CONVERSATION_ACTIVITY.COMPLETED_AT, CONVERSATION.CREATED_AT);
        return db.select(CONVERSATION.ID, MESSAGE.CONTENT, activity).from(CONVERSATION)
            .leftJoin(MESSAGE).on(MESSAGE.CONVERSATION_ID.eq(CONVERSATION.ID), MESSAGE.POSITION.eq(0))
            .leftJoin(CONVERSATION_ACTIVITY).on(CONVERSATION_ACTIVITY.CONVERSATION_ID.eq(CONVERSATION.ID))
            .where(CONVERSATION.OWNER.eq(owner))
            .orderBy(activity.desc(), CONVERSATION.ID)
            .fetch(row -> new ChatSummary(row.value1(), label(row.value2()), row.value3()));
    }

    private static String label(String firstMessage) {
        if (firstMessage == null) return "New conversation";
        String text = firstMessage.strip().replaceAll("(?U)\\s+", " ");
        if (text.codePointCount(0, text.length()) <= 64) return text;
        return text.substring(0, text.offsetByCodePoints(0, 63)) + "…";
    }

    boolean owns(String owner, String id) {
        return db.fetchExists(CONVERSATION, CONVERSATION.ID.eq(id), CONVERSATION.OWNER.eq(owner));
    }

    List<Message> history(String id) {
        return db.select(MESSAGE.ROLE, MESSAGE.CONTENT).from(MESSAGE)
            .where(MESSAGE.CONVERSATION_ID.eq(id)).orderBy(MESSAGE.POSITION)
            .fetch(row -> new Message(row.value1(), row.value2()));
    }

    List<Turn> turns(String id) {
        return db.selectFrom(CHAT_TURN)
            .where(CHAT_TURN.CONVERSATION_ID.eq(id))
            .orderBy(CHAT_TURN.ID)
            .fetch(row -> new Turn(row.getId(), row.getMessagePosition(), row.getStartedAt(),
                row.getDurationMs(), row.getModel(), row.getUncachedInputAndOutputTokens(),
                row.getError() == null ? "completed" : "failed", row.getError()));
    }

    void record(String id, int position, String prompt, ModelReply reply, Instant started, long durationMs) {
        db.transaction(config -> {
            var tx = config.dsl();
            boolean completed = reply.error() == null;
            if (completed) append(tx, id, position, prompt, reply.text());
            tx.insertInto(CHAT_TURN)
                .set(CHAT_TURN.CONVERSATION_ID, id)
                .set(CHAT_TURN.MESSAGE_POSITION, completed ? position : null)
                .set(CHAT_TURN.STARTED_AT, started.toString())
                .set(CHAT_TURN.DURATION_MS, durationMs)
                .set(CHAT_TURN.MODEL, reply.model())
                .set(CHAT_TURN.UNCACHED_INPUT_AND_OUTPUT_TOKENS, reply.uncachedInputAndOutputTokens())
                .set(CHAT_TURN.ERROR, reply.error())
                .execute();
        });
    }

    private void append(DSLContext tx, String id, int position, String prompt, String reply) {
        tx.insertInto(MESSAGE, MESSAGE.CONVERSATION_ID, MESSAGE.POSITION, MESSAGE.ROLE, MESSAGE.CONTENT)
            .values(id, position, "user", prompt)
            .values(id, position + 1, "assistant", reply)
            .execute();
        String now = Instant.now().toString();
        tx.insertInto(CONVERSATION_ACTIVITY)
            .set(CONVERSATION_ACTIVITY.CONVERSATION_ID, id)
            .set(CONVERSATION_ACTIVITY.COMPLETED_AT, now)
            .onConflict(CONVERSATION_ACTIVITY.CONVERSATION_ID).doUpdate()
            .set(CONVERSATION_ACTIVITY.COMPLETED_AT, now).execute();
    }
}
