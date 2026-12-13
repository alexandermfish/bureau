package bureau;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static org.junit.jupiter.api.Assertions.*;

class TurnTest {
    @TempDir Path directory;

    @Test
    void busyChatRejectsBeforeCallingModelAndReleasesAfterFailure() throws Exception {
        var calls = new AtomicInteger();
        var started = new CountDownLatch(1);
        var finish = new CountDownLatch(1);
        ChatModel model = input -> {
            if (calls.incrementAndGet() == 1) {
                started.countDown();
                finish.await(10, TimeUnit.SECONDS);
                throw new IOException("Offline");
            }
            return new ModelReply("OK", null, null, null);
        };
        try (var server = new TestServer(directory.resolve("busy.db"), "secret", model);
             var worker = Executors.newSingleThreadExecutor()) {
            var cli = new Cli(server.port(), "secret");
            String first = cli.query("new");
            String other = cli.query("new");
            var pending = worker.submit(() -> assertThrows(IOException.class,
                () -> cli.query("say", first, "hello")));
            try {
                assertTrue(started.await(5, TimeUnit.SECONDS));
                var busy = assertThrows(IOException.class, () -> cli.query("say", first, "again"));
                assertTrue(busy.getMessage().contains("409"));
                assertEquals(1, calls.get());
                assertEquals("OK", cli.query("say", other, "independent"));
            } finally {
                finish.countDown();
            }
            assertEquals("HTTP 502", pending.get().getMessage());
            assertEquals("OK", cli.query("say", first, "retry"));
            assertEquals(3, calls.get());
        }
    }

    @Test
    void limitIncludesInstructionsAndHistoryInUtf8() throws Exception {
        var calls = new AtomicInteger();
        var history = List.of(new Message("user", "tea"), new Message("assistant", "OK"),
                              new Message("user", "☕"));
        int limit = CodexChat.input(history).length;
        try (var server = new TestServer(directory.resolve("limit.db"), "secret", input -> {
            calls.incrementAndGet();
            return new ModelReply("OK", null, null, null);
        }, limit)) {
            var cli = new Cli(server.port(), "secret");
            String id = cli.query("new");
            cli.query("say", id, "tea");
            try (var http = HttpClient.newHttpClient()) {
                var request = HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + server.port() + "/api/v1/chats/" + id))
                    .header("Authorization", "Bearer secret")
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString("{\"content\":\"☕!\"}")).build();
                var response = http.send(request, HttpResponse.BodyHandlers.ofString());
                assertEquals(413, response.statusCode());
                assertTrue(response.body().contains("start a new chat"), response.body());
            }
            assertEquals(1, calls.get());
            assertEquals("user: tea\nassistant: OK", cli.query("history", id));
            assertEquals("OK", cli.query("say", id, "☕"));
            assertEquals(2, calls.get());
        }
    }
}
