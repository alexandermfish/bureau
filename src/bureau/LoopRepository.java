package bureau;

import com.google.gson.Gson;
import java.util.Optional;
import org.jooq.DSLContext;

import static bureau.tables.Tables.LOOP_VERSION;

record LoopRepository(DSLContext db) {
    private static final Gson JSON = new Gson();

    Optional<Loop> find(String id, int version) {
        return db.select(LOOP_VERSION.DEFINITION)
            .from(LOOP_VERSION)
            .where(LOOP_VERSION.ID.eq(id), LOOP_VERSION.VERSION.eq(version))
            .fetchOptional(row -> JSON.fromJson(row.value1(), Loop.class));
    }

    void save(Loop loop) {
        int inserted = db.insertInto(LOOP_VERSION)
            .set(LOOP_VERSION.ID, loop.id())
            .set(LOOP_VERSION.VERSION, loop.version())
            .set(LOOP_VERSION.DEFINITION, JSON.toJson(loop))
            .onConflict(LOOP_VERSION.ID, LOOP_VERSION.VERSION).doNothing()
            .execute();
        if (inserted == 0 && find(loop.id(), loop.version()).filter(loop::equals).isEmpty()) {
            throw new IllegalArgumentException("Changed loop requires a new version: " + loop.id());
        }
    }
}
