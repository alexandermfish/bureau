package bureau;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static org.junit.jupiter.api.Assertions.*;

class ChatTest {
    @TempDir Path directory;

    @Test
    void chatWorksWithoutTheDemoRecorder() throws Exception {
        Path file = directory.resolve("lab.db");
        try (var server = new TestServer(file, "test", input -> fail("Unexpected model call"))) {
            var cli = new Cli(server.port(), "test");
            assertEquals(cli.query("new"), cli.query("chats"));
            var curl = new ProcessBuilder("curl", "-q", "-sS", "--max-time", "5", "-o", "/dev/null",
                "-w", "%{http_code}", "-H", "Authorization: Bearer test",
                "http://127.0.0.1:" + server.port() + "/api/v1/projects/demo/runs").start();
            assertEquals(0, curl.waitFor());
            assertEquals("404", curl.inputReader().readLine());
            assertThrows(IllegalArgumentException.class, () -> cli.query("runs"));
        }
        assertTrue(Database.open(file).fetch("""
            select name from sqlite_master where type = 'table' and name in ('loop_version', 'run')
            """).isEmpty());
    }

    private void append(ConversationRepository chats, String id, int position, String prompt, String text) {
        chats.record(id, position, prompt, new ModelReply(text, null, null, null), java.time.Instant.now(), 0);
    }

    @Test
    void summariesArePrivateAndOrderedByLastTurnAfterRestart() throws Exception {
        Path file = directory.resolve("summaries.db");
        var chats = new ConversationRepository(Database.open(file));
        String hidden = chats.create("Someone else");
        String older = chats.create("Alex");
        append(chats, older, 0, "Plan\n  Monday", "OK");
        String newer = chats.create("Alex");
        append(chats, newer, 0, "Plan Tuesday", "OK");
        String empty = chats.create("Alex");
        append(chats, older, 2, "Follow up", "OK");
        try (var server = new TestServer(file, "secret", history -> fail("Unexpected model call"))) {
            var client = new Cli(server.port(), "secret");
            String list = client.query("recent");
            assertTrue(list.lines().findFirst().orElseThrow().contains(older));
            assertTrue(list.contains("Plan Monday"));
            assertTrue(list.contains("Plan Tuesday"));
            assertTrue(list.contains("New conversation"));
            assertFalse(list.contains(hidden));
            assertEquals(List.of(empty, newer, older), client.query("chats").lines().toList());
            assertTrue(client.query("history", older).contains("Follow up"));
            assertThrows(IOException.class, () -> new Cli(server.port(), "wrong").query("recent"));
        }
    }

    @Test
    void logInAndResumeAfterRestart() throws Exception {
        Path file = directory.resolve("chat.db");
        var server = new TestServer(file, "secret", history -> new ModelReply("Remembered", null, null, null));
        String id;
        try {
            int port = server.port();
            var stranger = new Cli(port, "wrong");
            assertThrows(IOException.class, () -> stranger.query("chats"));
            var client = new Cli(port, "secret");
            assertEquals("Alex", client.query("whoami"));
            id = client.query("new");
            assertEquals("Remembered", client.query("say", id, "Remember green"));
            assertThrows(IOException.class, () -> stranger.query("history", id));
        } finally {
            server.close();
        }

        var reopened = new TestServer(file, "secret", input -> {
            assertArrayEquals(CodexChat.input(List.of(new Message("user", "Remember green"),
                new Message("assistant", "Remembered"), new Message("user", "Which colour?"))), input);
            return new ModelReply("green", null, null, null);
        });
        try {
            var client = new Cli(reopened.port(), "secret");
            assertTrue(client.query("chats").contains(id));
            assertEquals("green", client.query("say", id, "Which colour?"));
            assertEquals("user: Remember green\nassistant: Remembered\nuser: Which colour?\nassistant: green",
                client.query("history", id));
        } finally {
            reopened.close();
        }
    }

    @Test
    void staleReplyCannotReplaceACompletedTurn() throws Exception {
        var chats = new ConversationRepository(Database.open(directory.resolve("race.db")));
        String id = chats.create("Alex");
        append(chats, id, 0, "first", "saved");
        assertThrows(org.jooq.exception.IntegrityConstraintViolationException.class,
            () -> append(chats, id, 0, "late", "stale"));
        assertEquals(List.of(new Message("user", "first"), new Message("assistant", "saved")),
            chats.history(id));
        assertFalse(chats.owns("another account", id));
        assertTrue(chats.list("another account").isEmpty());
    }

    @Test
    void failedReplyLeavesNoPartialTurn() throws Exception {
        var server = new TestServer(directory.resolve("chat.db"), "secret",
            history -> { throw new IOException("private provider error"); });
        try {
            var client = new Cli(server.port(), "secret");
            var id = client.query("new");
            assertEquals("HTTP 502", assertThrows(IOException.class,
                () -> client.query("say", id, "hello")).getMessage());
            assertEquals("", client.query("history", id));
        } finally {
            server.close();
        }
    }
}
