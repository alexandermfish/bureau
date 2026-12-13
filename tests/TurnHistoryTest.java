package bureau;

import com.google.gson.JsonParser;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Path;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static org.junit.jupiter.api.Assertions.*;

class TurnHistoryTest {
    @TempDir Path directory;

    @Test
    void turnHistorySurvivesRestartWithoutLeakingContentOrErrors() throws Exception {
        Path database = directory.resolve("history.db");
        var count = new AtomicInteger();
        String id;
        try (var server = new TestServer(database, "secret", input -> {
            if (count.getAndIncrement() == 0) throw new IOException("sensitive diagnostic");
            return new ModelReply("private reply", "example-model", 1234L, null);
        })) {
            var cli = new Cli(server.port(), "secret");
            id = cli.query("new");
            assertThrows(IOException.class, () -> cli.query("say", id, "private prompt"));
            assertEquals("private reply", cli.query("say", id, "private prompt"));
        }
        String other = new ConversationRepository(Database.open(database)).create("another person");
        try (var server = new TestServer(database, "secret", input -> fail());
             var http = HttpClient.newHttpClient()) {
            assertEquals(401, get(http, server.port(), id, "wrong").statusCode());
            assertEquals(404, get(http, server.port(), other, "secret").statusCode());
            var response = get(http, server.port(), id, "secret");
            assertEquals(200, response.statusCode());
            assertFalse(response.body().contains("sensitive"));
            assertFalse(response.body().contains("private"));
            var turns = JsonParser.parseString(response.body()).getAsJsonArray();
            assertEquals(2, turns.size());
            var failed = turns.get(0).getAsJsonObject();
            assertEquals("failed", failed.get("outcome").getAsString());
            assertEquals("provider_io", failed.get("error").getAsString());
            assertTrue(failed.get("model").isJsonNull());
            assertTrue(failed.get("uncachedInputAndOutputTokens").isJsonNull());
            var success = turns.get(1).getAsJsonObject();
            assertEquals("completed", success.get("outcome").getAsString());
            assertEquals("example-model", success.get("model").getAsString());
            assertEquals(1234, success.get("uncachedInputAndOutputTokens").getAsLong());
            assertTrue(success.get("durationMs").getAsLong() >= 0);
            assertEquals(0, success.get("messagePosition").getAsInt());
            assertNotEquals(failed.get("id"), success.get("id"));
        }
    }

    private HttpResponse<String> get(HttpClient http, int port, String id, String token) throws Exception {
        var uri = URI.create("http://127.0.0.1:" + port + "/api/v1/chats/" + id + "/turns");
        var request = HttpRequest.newBuilder(uri).header("Authorization", "Bearer " + token).build();
        return http.send(request, HttpResponse.BodyHandlers.ofString());
    }

    @Test
    void parsesModelRerouteAndUsageWithoutTreatingReplyTextAsMetadata() {
        var summary = new CodexSummary();
        """
            OpenAI Codex v0.177.4
            --------
            workdir: /tmp
            model: first
            provider: openai
            --------
            user
            model: fake
            model rerouted: first -> second
            codex
            model: fake
            tokens used
            1,234
            """.lines().forEach(summary::accept);
        assertEquals("second", summary.model());
        assertEquals(1234L, summary.tokens());
        summary.accept("more reply text");
        assertNull(summary.tokens());
    }
}
