package bureau;

import com.google.gson.Gson;
import java.io.IOException;
import java.nio.file.Path;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;
import org.jooq.DSLContext;

import static bureau.tables.Tables.LOOP_VERSION;
import static bureau.tables.Tables.RUN;

final class RunStore {
    private static final Gson JSON = new Gson();
    private final DSLContext db;

    public static void main(String[] args) throws IOException, SQLException {
        if (args.length != 2 || args[1].isBlank()) {
            throw new IllegalArgumentException("Usage: make import FILE=recording.json");
        }
        Snapshot recording = Snapshot.load(Path.of(args[1]));
        new RunStore(Path.of(args[0])).save(recording);
        System.out.println("Recorded runs: " + recording.runs().stream().map(Run::id).toList());
    }

    RunStore(Path database) throws SQLException, IOException {
        this(Database.open(database));
    }

    RunStore(DSLContext db) {
        this.db = db;
    }

    void save(Snapshot snapshot) {
        var date = LocalDate.parse(snapshot.observedOn());
        Loop loop = snapshot.loop();
        if (loop == null || loop.id().isBlank() || loop.steps().isEmpty() || snapshot.runs().isEmpty()) {
            throw new IllegalArgumentException("Supply a named loop with steps and at least one run");
        }
        db.transaction(configuration -> {
            var transaction = configuration.dsl();
            new LoopRepository(transaction).save(loop);
            for (Run run : snapshot.runs()) {
                saveRun(transaction, loop, date, run, snapshot.options());
            }
        });
    }

    private void saveRun(DSLContext transaction, Loop loop, LocalDate date, Run run, List<Option> options) {
        if (!run.id().matches("[A-Za-z0-9_-]+") || run.ticket().isBlank() || run.attempts().isEmpty()
                || run.loopVersion() != loop.version()
                || run.attempts().stream().anyMatch(attempt -> !loop.steps().contains(attempt.step()))) {
            throw new IllegalArgumentException("Invalid run or loop reference: " + run.id());
        }
        String recording = JSON.toJson(run);
        String prices = JSON.toJson(options);
        var existing = transaction.selectFrom(RUN).where(RUN.ID.eq(run.id())).fetchOne();
        if (existing != null) {
            if (!loop.id().equals(existing.getLoopId()) || !date.toString().equals(existing.getObservedOn())
                    || !recording.equals(existing.getRecording()) || !prices.equals(existing.getOptions())) {
                throw new IllegalArgumentException("Conflicting run ID: " + run.id());
            }
            return;
        }
        transaction.insertInto(RUN)
            .set(RUN.ID, run.id())
            .set(RUN.LOOP_ID, loop.id())
            .set(RUN.VERSION, loop.version())
            .set(RUN.OBSERVED_ON, date.toString())
            .set(RUN.RECORDING, recording)
            .set(RUN.OPTIONS, prices)
            .set(RUN.DECISION, JSON.toJson(run.decide(date, options)))
            .execute();
    }

    List<String> ids() {
        return db.select(RUN.ID).from(RUN).orderBy(RUN.rowid()).fetch(RUN.ID);
    }

    Server.Report find(String id) {
        return db.select(RUN.OBSERVED_ON, RUN.RECORDING, RUN.DECISION, LOOP_VERSION.DEFINITION)
            .from(RUN).join(LOOP_VERSION).onKey()
            .where(RUN.ID.eq(id))
            .fetchOne(row -> new Server.Report(row.value1(),
                JSON.fromJson(row.value2(), Run.class),
                JSON.fromJson(row.value3(), Decision.class),
                JSON.fromJson(row.value4(), Loop.class)));
    }
}
