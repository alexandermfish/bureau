package bureau;

import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.jooq.DSLContext;
import org.springframework.stereotype.Repository;

import static bureau.tables.Tables.*;

record Message(String role, String content) {}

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

    boolean owns(String owner, String id) {
        return db.fetchExists(CONVERSATION, CONVERSATION.ID.eq(id), CONVERSATION.OWNER.eq(owner));
    }

    List<Message> history(String id) {
        return db.select(MESSAGE.ROLE, MESSAGE.CONTENT).from(MESSAGE)
            .where(MESSAGE.CONVERSATION_ID.eq(id)).orderBy(MESSAGE.POSITION)
            .fetch(row -> new Message(row.value1(), row.value2()));
    }

    // The composite primary key rejects a second reply to the same history.
    void append(String id, int position, String prompt, String reply) {
        db.insertInto(MESSAGE, MESSAGE.CONVERSATION_ID, MESSAGE.POSITION, MESSAGE.ROLE, MESSAGE.CONTENT)
            .values(id, position, "user", prompt)
            .values(id, position + 1, "assistant", reply)
            .execute();
    }
}
