package bureau;

import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static org.junit.jupiter.api.Assertions.*;

class PersistenceTest {
    @TempDir Path directory;

    @Test
    void loopDefinitionsArePinnedByIdAndVersion() throws Exception {
        var file = directory.resolve("loops.db");
        var demo = Snapshot.load(Path.of("demo.json"));
        var store = new RunStore(file);
        store.save(demo);
        var loop = demo.loop();
        var edited = new Loop(loop.id(), loop.version(), List.of("Write", "Check", "Publish"));
        var conflict = new Snapshot(demo.observedOn(), demo.options(), demo.runs(), edited);
        assertThrows(IllegalArgumentException.class, () -> store.save(conflict));

        var loops = new LoopRepository(Database.open(file));
        assertEquals(loop, loops.find(loop.id(), loop.version()).orElseThrow());
        assertTrue(loops.find(loop.id(), loop.version() + 1).isEmpty());
        assertTrue(loops.find("other", loop.version()).isEmpty());
    }

    @Test
    void restartRestoresRecordedWorkWithoutTheSourceFile() throws Exception {
        Path database = directory.resolve("bureau.db");
        var demo = Snapshot.load(Path.of("demo.json"));
        var store = new RunStore(database);
        store.save(demo);
        store.save(demo);

        var reopened = new RunStore(database);
        assertEquals(List.of("retry", "due", "learning"), reopened.ids());
        var report = reopened.find("retry");
        assertEquals(demo.find("retry"), report.run());
        assertEquals(demo.loop(), report.loop());
        assertEquals(demo.observedOn(), report.observedOn());
        var server = new TestServer(database, "test", history -> "unused");
        try {
            var cli = new Cli(server.port(), "test");
            String output = cli.query("run", "retry");
            assertTrue(output.contains("Current: Write #2"));
            assertTrue(output.contains("duplicate row"));
        } finally {
            server.close();
        }
    }

    @Test
    void conflictingRunRollsBackEarlierInserts() throws Exception {
        var store = new RunStore(directory.resolve("bureau.db"));
        var demo = Snapshot.load(Path.of("demo.json"));
        store.save(new Snapshot(demo.observedOn(), demo.options(), List.of(demo.find("due")), demo.loop()));
        var conflict = new Snapshot("2026-12-13", demo.options(), demo.runs(), demo.loop());
        assertThrows(IllegalArgumentException.class, () -> store.save(conflict));
        assertEquals(List.of("due"), store.ids());
        assertEquals(demo.observedOn(), store.find("due").observedOn());
    }
}
