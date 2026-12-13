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
    void logInAndResumeAfterRestart() throws Exception {
        Path file = directory.resolve("chat.db");
        var server = new TestServer(file, "secret", history -> "Remembered");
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

        var reopened = new TestServer(file, "secret", history -> {
            assertEquals(List.of(new Message("user", "Remember green"),
                new Message("assistant", "Remembered"), new Message("user", "Which colour?")), history);
            return "green";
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
        chats.append(id, 0, "first", "saved");
        assertThrows(org.jooq.exception.IntegrityConstraintViolationException.class,
            () -> chats.append(id, 0, "late", "stale"));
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
