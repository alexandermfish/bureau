package bureau;

import java.nio.file.Files;
import java.nio.file.Path;
import java.net.ServerSocket;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.security.crypto.bcrypt.BCrypt;
import static java.nio.charset.StandardCharsets.UTF_8;
import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

class WebCliTest {
    private String url;
    private Path cookies;

    @Test
    void onlyWhoamiIsAvailable(@TempDir Path dir) throws Exception {
        try (var api = new TestServer(dir.resolve("lab.db"), "test", input -> fail())) {
            assertEquals(List.of("GET /api/v1/me"), api.apiRoutes());
            assertEquals("Alex", new Cli(api.port(), "test").query("whoami"));
            assertThrows(java.io.IOException.class, () -> new Cli(api.port(), "wrong").query("whoami"));
            assertFalse(Files.exists(dir.resolve("lab.db")));
        }
    }

    @Test
    void terminalDoesNotPollActivity() throws Exception {
        var script = Files.readString(Path.of("tools/web/public/app.js"));
        assertFalse(script.contains("request('activity')"));
        assertFalse(script.contains("setTimeout(refresh"));
        assertFalse(script.contains("setInterval("));
    }

    @Test
    void sidebarListsCurrentRoutesSeparatelyFromIdeas(@TempDir Path dir) throws Exception {
        String page = Files.readString(Path.of("tools/web/public/index.html"));
        assertTrue(page.contains("<aside"));
        int current = page.indexOf("Current features");
        int next = page.indexOf("Possible next steps");
        assertTrue(current >= 0 && next > current);
        var guide = page.substring(current, next);
        var tips = Pattern.compile("<button[^>]*>[^<]+<code>[^<]+</code></button>\\s*<span>[^<]+</span>")
            .matcher(guide).results().count();
        var endpoints = Pattern.compile("<code>([A-Z]+ /api/v1/[^<]+)</code>")
            .matcher(guide).results().map(match -> match.group(1)).sorted().toList();
        assertEquals(endpoints.size(), tips, "Each endpoint needs a keyboard-accessible example");
        try (var server = new TestServer(dir.resolve("features.db"), "test", input -> fail())) {
            assertFalse(endpoints.isEmpty());
            assertEquals(server.apiRoutes(), endpoints);
        }
    }

    @Test
    void blockedAttemptsDoNotExtendTheMinute(@TempDir Path dir) {
        var session = new BrowserSession(dir.resolve("test.db"));
        String credential = "Alex " + BCrypt.hashpw("short", BCrypt.gensalt(4));
        assertEquals(0, session.check("bad", credential, () -> 0));
        assertEquals(0, session.check("bad", credential, () -> 0));
        assertEquals(60, session.check("bad", credential, () -> 0));
        assertEquals(1, session.check("short", credential, () -> TimeUnit.SECONDS.toNanos(59)));
        assertEquals(-1, session.check("short", credential, () -> TimeUnit.SECONDS.toNanos(60)));
    }

    @Test
    void browserBoundary(@TempDir Path dir) throws Exception {
        String caddy = System.getenv("BUREAU_TEST_CADDY");
        assumeTrue(caddy != null);
        try (var socket = new ServerSocket(0)) {
            url = "http://127.0.0.1:" + socket.getLocalPort();
        }
        cookies = dir.resolve("cookies");
        Files.writeString(dir.resolve("login.conf"), "Alex " + BCrypt.hashpw("test", BCrypt.gensalt(4)));
        try (var api = new TestServer(dir.resolve("web.db"), "test-only-token",
                input -> new ModelReply("fake answer", null, null, null))) {
            String config = Files.readString(Path.of("tools/web/Caddyfile"))
                .replace("bureau.alexander.fish {", url + " {")
                .replace("/srv/bureau", Path.of("tools/web/public").toAbsolutePath().toString())
                .replace("/etc/caddy/bureau", dir.toString())
                .replace("127.0.0.1:8765", "127.0.0.1:" + api.port());
            Files.writeString(dir.resolve("api.conf"), "header_up Authorization \"Bearer test-only-token\"");
            var file = Files.writeString(dir.resolve("Caddyfile"), "{\n admin off\n}\n" + config);
            var builder = new ProcessBuilder(caddy, "run", "--config", file.toString());
            builder.environment().put("XDG_CONFIG_HOME", dir.toString());
            var process = builder.inheritIO().start();
            try {
                check("/cli", 303, "--retry", "3", "--retry-connrefused");
                assertTrue(check("/cli/login", 200).contains("type=\"password\""));
                assertTrue(check("/cli/login.js", 200).contains("tools/web/set-password"));
                check("/cli/api/activity", 401);
                String origin = "Origin: https://bureau.alexander.fish";
                check("/cli/session", 403, "-d", "password=test");
                check("/cli/session", 401, "-H", origin, "-d", "password=wrong");
                check("/cli/session", 204, "-H", origin, "-d", "password=test");
                assertTrue(Files.readString(cookies).contains("#HttpOnly_"));
                assertTrue(check("/cli", 200).contains("Bureau"));
                check("/api/v1/activity", 404);
                check("/cli/api/activity", 200);
                check("/cli/demo.json", 404);
                check("/cli/api/planning/allocate", 403, "--json", "{}", "-H", origin);
                check("/cli/api/chats", 403, "--json", "{}");
                check("/cli/api/chats", 403, "--json", "{}", "-H", "Origin: https://other.invalid");
                String id = check("/cli/api/chats", 200, "--json", "{}",
                    "-H", "Origin: https://bureau.alexander.fish");
                assertEquals("fake answer", check("/cli/api/chats/" + id, 200,
                    "--json", "{\"content\":\"hello\"}", "-H", "Origin: https://bureau.alexander.fish"));
                check("/cli/api/chats/" + id, 404);
                check("/cli/logout", 204, "-H", origin, "-d", "");
                check("/cli/api/activity", 401);
                check("/cli/session", 401, "-H", origin, "-d", "password=wrong");
                check("/cli/session", 401, "-H", origin, "-d", "password=wrong");
                check("/cli/session", 429, "-H", origin, "-d", "password=wrong");
                assertTrue(Files.readString(Path.of(cookies + ".headers")).toLowerCase().contains("retry-after: 60"));
                check("/cli/session", 429, "-H", origin, "-d", "password=test");
            } finally {
                process.destroy();
                if (!process.waitFor(5, TimeUnit.SECONDS)) process.destroyForcibly();
            }
        }
    }

    private String check(String path, int code, String... args) throws Exception {
        var cmd = new ArrayList<>(List.of("curl", "-q", "-sS", "--max-time", "5", "-w", "%{http_code}", url + path));
        cmd.addAll(List.of("-b", cookies.toString(), "-c", cookies.toString(), "-D", cookies + ".headers"));
        cmd.addAll(List.of(args));
        var proc = new ProcessBuilder(cmd).start();
        String body = new String(proc.getInputStream().readAllBytes(), UTF_8);
        assertEquals(0, proc.waitFor());
        assertFalse(body.contains("test-only-token"));
        assertFalse(Files.readString(Path.of(cookies + ".headers")).toLowerCase().contains("www-authenticate: basic"));
        assertEquals(String.valueOf(code), body.substring(body.length() - 3), path);
        return body.substring(0, body.length() - 3);
    }
}
