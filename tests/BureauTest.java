package bureau;

import java.io.IOException;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static org.junit.jupiter.api.Assertions.*;

class BureauTest {
    private final Snapshot demo = Snapshot.load(Path.of("demo.json"));
    private final Run retry = demo.find("retry");

    BureauTest() throws IOException {}

    @Test
    void inspectRetryThroughAuthenticatedCli(@TempDir Path directory) throws Exception {
        var store = new RunStore(directory.resolve("bureau.db"));
        store.save(demo);
        var server = new TestServer(directory.resolve("bureau.db"), "test", history -> "unused");
        try {
            int port = server.port();
            var client = new Cli(port, "test");
            assertTrue(client.query("runs").contains("retry"));
            String report = client.query("run", "retry");
            assertTrue(report.contains("Current: Write #2"));
            assertTrue(report.contains("duplicate row"));
            assertTrue(report.contains("accepted"));
            assertTrue(report.contains("Recommend B"));
            assertTrue(report.contains("14p"));
            assertTrue(report.contains("11.5p"));
            assertEquals("HTTP 404", assertThrows(IOException.class,
                () -> client.query("run", "missing")).getMessage());
            assertEquals("HTTP 401", assertThrows(IOException.class,
                () -> new Cli(port, "wrong").query("runs")).getMessage());
        } finally {
            server.close();
        }
    }

    @Test
    void reviewBecomesDueBeforeAnyCandidateIsPriced() {
        var due = LocalDate.parse(retry.reviewDue());
        assertEquals("B", retry.decide(due.minusDays(1), demo.options()).model());
        var handoff = retry.decide(due, demo.options());
        assertNull(handoff.model());
        assertTrue(handoff.reason().contains("review due"));
        assertTrue(handoff.reason().contains("SQL uniqueness"));
        assertTrue(handoff.candidates().isEmpty());
        var learner = demo.find("learning").decide(due.minusDays(1), demo.options());
        assertTrue(learner.reason().contains("rank"));
        assertNull(learner.model());
    }

    @Test
    void cheapestQualifiedOptionChangesWithRiskAndTools() {
        var date = LocalDate.parse(demo.observedOn());
        var cheaper = new Option("A", List.of("sql"), 2, 0.1, 30);
        var missingTool = new Option("A", List.of(), 2, 0.1, 30);
        var unreliable = new Option("C", List.of("sql"), 1, 0.9, 0);
        var b = demo.options().getLast();
        assertEquals("B", retry.decide(date, demo.options()).model());
        assertEquals("A", retry.decide(date, List.of(b, cheaper)).model());
        assertEquals("B", retry.decide(date, List.of(b, missingTool, unreliable)).model());
        var blocked = retry.decide(date, List.of(missingTool, unreliable));
        assertNull(blocked.model());
        assertEquals(2, blocked.candidates().size());
        assertTrue(blocked.reason().contains("Hold"));
    }
}
