package bureau;

import com.google.gson.JsonArray;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static java.nio.charset.StandardCharsets.UTF_8;
import static java.util.concurrent.TimeUnit.SECONDS;
import static org.junit.jupiter.api.Assertions.*;

class ActivityTest {
    @TempDir Path directory;
    private static final String TOKEN = "private-test-token";
    private String base;

    @Test
    void slowPollCannotHoldUpOtherPollsOrCompletions() throws Exception {
        var activity = new Activity();
        var id = activity.start("Alex", "/api/v1/chats/example");
        var entered = new CountDownLatch(1);
        var release = new CountDownLatch(1);
        try (var workers = Executors.newVirtualThreadPerTaskExecutor()) {
            var slow = workers.submit(() -> activity.list(() -> {
                entered.countDown();
                try {
                    release.await();
                } catch (InterruptedException e) {
                    throw new AssertionError(e);
                }
                return "Alex";
            }));
            try {
                assertTrue(entered.await(5, SECONDS));
                workers.submit(() -> activity.finish(id, true)).get(2, SECONDS);
                var rows = workers.submit(() -> activity.list(() -> "Alex")).get(2, SECONDS);
                assertEquals("succeeded", rows.getFirst().state());
            } finally {
                release.countDown();
            }
            assertEquals(id, slow.get().getFirst().requestId());
        }
    }

    @Test
    void curlSeesChatBeforeAndAfterTheFakeReply() throws Exception {
        var entered = new CountDownLatch(1);
        var release = new CountDownLatch(1);
        var database = directory.resolve("activity.db");
        try (var server = new TestServer(database, TOKEN, input -> {
            entered.countDown();
            if (!release.await(15, SECONDS)) throw new AssertionError("Reply never released");
            return new ModelReply("private reply", "fake-model", 42L, null);
        })) {
            base = "http://127.0.0.1:" + server.port();
            String chat = "/api/v1/chats/" + new Cli(server.port(), TOKEN).query("new");
            var headers = directory.resolve("headers");
            var post = curl(chat, "--dump-header", headers.toString(),
                "--json", "{\"content\":\"private prompt\"}");
            try {
                assertTrue(entered.await(10, SECONDS));
                var running = activity();
                assertEquals(1, running.size());
                var item = running.get(0).getAsJsonObject();
                assertEquals("running", item.get("state").getAsString());
                assertEquals("chat", item.get("action").getAsString());
                Instant.parse(item.get("startedAt").getAsString());
                assertTrue(item.get("elapsedMs").getAsLong() >= 0);
                assertTrue(post.isAlive());
                release.countDown();
                assertEquals("private reply", response(post, 200));
                var recent = activity();
                assertEquals(1, recent.size());
                var done = recent.get(0).getAsJsonObject();
                assertFalse(item.get("requestId").getAsString().isBlank());
                assertEquals(item.get("requestId"), done.get("requestId"));
                assertTrue(Files.readAllLines(headers).stream().anyMatch(line ->
                    line.equalsIgnoreCase("X-Request-Id: " + done.get("requestId").getAsString())));
                assertEquals(item.get("startedAt"), done.get("startedAt"));
                assertTrue(done.get("elapsedMs").getAsLong() >= item.get("elapsedMs").getAsLong());
                assertEquals("succeeded", done.get("state").getAsString());
                assertEquals(chat, done.get("conversation").getAsString());
                assertEquals(chat + "/turns", done.get("turns").getAsString());
                var turns = JsonParser.parseString(response(curl(chat + "/turns"), 200)).getAsJsonArray();
                var turn = turns.get(0).getAsJsonObject();
                assertEquals("fake-model", turn.get("model").getAsString());
                assertEquals(42, turn.get("uncachedInputAndOutputTokens").getAsInt());
                assertEquals(recent, activity());
            } finally {
                release.countDown();
            }
        }
        try (var restarted = new TestServer(database, TOKEN, input -> fail())) {
            base = "http://127.0.0.1:" + restarted.port();
            assertEquals(0, activity().size());
        }
    }

    @Test
    void failedRequestsLeaveNoRunningRowsOrDiagnostics() throws Exception {
        var calls = new AtomicInteger();
        try (var server = new TestServer(directory.resolve("fail.db"), TOKEN, input -> {
            if (calls.getAndIncrement() == 0) throw new IOException("private provider error");
            throw new IllegalStateException("private exception");
        })) {
            base = "http://127.0.0.1:" + server.port();
            String chat = "/api/v1/chats/" + new Cli(server.port(), TOKEN).query("new");
            response(request("/api/v1/activity"), 401);
            response(request(chat, "--json", "{}"), 401);
            assertEquals(0, activity().size());
            response(submit(chat), 502);
            response(submit(chat), 500);
            var rows = activity();
            assertEquals(2, rows.size());
            for (var row : rows) {
                var entry = row.getAsJsonObject();
                assertEquals("failed", entry.get("state").getAsString());
                assertEquals(chat + "/turns", entry.get("turns").getAsString());
            }
        }
    }

    @Test
    void unknownPostsDoNotCreateActivity() throws Exception {
        try (var server = new TestServer(directory.resolve("unknown.db"), TOKEN, input -> fail())) {
            base = "http://127.0.0.1:" + server.port();
            for (String route : List.of("advise", "allocate")) {
                response(curl("/api/v1/planning/" + route, "--json", "{}"), 404);
            }
            assertTrue(activity().isEmpty());
        }
    }

    @Test
    void rolloverPreservesActiveWorkAndSeparatesOwners() {
        var activity = new Activity();
        var active = activity.start("Alex", "/api/v1/chats/example");
        var other = activity.start("Sam", "/api/v1/chats/example");
        for (int i = 0; i <= Activity.RECENT_LIMIT; i++) {
            activity.finish(activity.start("Alex", "/api/v1/chats/example"), true);
        }
        var visible = activity.list(() -> "Alex");
        assertEquals(Activity.RECENT_LIMIT + 1, visible.size());
        assertEquals(active, visible.getLast().requestId());
        assertEquals("running", visible.getLast().state());
        activity.finish(other, false);
        assertEquals(1, activity.list(() -> "Sam").size());
        assertEquals(other, activity.list(() -> "Sam").getFirst().requestId());
        assertTrue(activity.list(() -> "Alex").stream().noneMatch(item -> item.requestId().equals(other)));
    }

    private JsonArray activity() throws Exception {
        String body = response(curl("/api/v1/activity"), 200);
        assertFalse(body.contains("private"));
        return JsonParser.parseString(body).getAsJsonArray();
    }

    private Process submit(String path) throws Exception {
        return curl(path, "--json", "{\"content\":\"private prompt\"}");
    }

    private Process curl(String path, String... options) throws Exception {
        var args = new ArrayList<>(List.of("-H", "Authorization: Bearer " + TOKEN));
        args.addAll(List.of(options));
        return request(path, args.toArray(String[]::new));
    }

    private Process request(String path, String... options) throws Exception {
        var args = new ArrayList<>(List.of("curl", "-q", "-sS", "--max-time", "20", "-w", "%{http_code}", base + path));
        args.addAll(List.of(options));
        return new ProcessBuilder(args).redirectError(ProcessBuilder.Redirect.INHERIT).start();
    }

    private String response(Process process, Integer... statuses) throws Exception {
        String output = new String(process.getInputStream().readAllBytes(), UTF_8);
        assertEquals(0, process.waitFor());
        int status = Integer.parseInt(output.substring(output.length() - 3));
        assertTrue(List.of(statuses).contains(status), "Unexpected HTTP status " + status);
        return output.substring(0, output.length() - 3);
    }
}
