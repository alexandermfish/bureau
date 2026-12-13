package bureau;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.PosixFilePermissions;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import static java.nio.charset.StandardCharsets.UTF_8;
import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

class LiteCliTest {
    @Test
    void terminalUsesPrivateTokenAndShowsLiveActivity(@TempDir Path home) throws Exception {
        assumeTrue(System.getenv("BUREAU_TEST_NODE") != null, "Set BUREAU_TEST_NODE to Node 24");
        String token = "throwaway-test-token";
        var file = Files.createDirectories(home.resolve(".config/bureau")).resolve("bureau.token");
        Files.writeString(file, token, UTF_8);
        Files.setPosixFilePermissions(file, PosixFilePermissions.fromString("rw-------"));
        try (var server = new TestServer(home.resolve("cli.db"), token,
                input -> new ModelReply("simulated answer", null, null, null))) {
            var command = new ProcessBuilder(System.getenv("BUREAU_TEST_NODE"), "tools/cli.ts")
                .redirectErrorStream(true);
            command.environment().put("HOME", home.toString());
            command.environment().put("BUREAU_PORT", Integer.toString(server.port()));
            command.environment().remove("BUREAU_TOKEN");
            command.environment().put("PATH", home.toString());
            var process = command.start();
            try (var input = process.outputWriter(UTF_8)) {
                input.write("c hello world\nr\ni\np\nq\n");
            }
            assertTrue(process.waitFor(15, TimeUnit.SECONDS));
            String text = new String(process.getInputStream().readAllBytes(), UTF_8);
            assertFalse(text.contains(token));
            assertEquals(0, process.exitValue(), text);
            assertTrue(text.contains("simulated answer"), text);
            assertTrue(text.contains("succeeded"), text);
            assertTrue(text.contains("POST /api/v1/chats/"), text);
            assertTrue(text.contains("GET /api/v1/activity"), text);
        }
    }
}
