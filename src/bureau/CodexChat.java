package bureau;

import com.google.gson.Gson;
import java.io.IOException;
import java.nio.file.Files;
import java.util.List;
import java.util.concurrent.TimeUnit;

import static java.nio.charset.StandardCharsets.UTF_8;
import static java.lang.ProcessBuilder.Redirect.DISCARD;

final class CodexChat implements ChatModel {
    static byte[] input(List<Message> history) {
        String prompt = """
            Answer the final user message as a conversational assistant. Use only this
            conversation for context. Do not invoke tools or access files.
            """ + new Gson().toJson(history);
        return prompt.getBytes(UTF_8);
    }

    @Override
    public ModelReply reply(byte[] prompt) throws IOException, InterruptedException {
        var directory = Files.createTempDirectory("bureau-turn-");
        var answer = directory.resolve("reply.txt");
        var command = new ProcessBuilder("codex", "exec", "--ephemeral", "--ignore-user-config",
            "--skip-git-repo-check", "--sandbox", "read-only", "-c", "forced_login_method=\"chatgpt\"",
            "--disable", "shell_tool", "--disable", "apps", "--disable", "plugins",
            "--disable", "multi_agent", "-c", "web_search=\"disabled\"",
            "--color", "never", "--output-last-message", answer.toString(), "-");
        command.directory(directory.toFile()).redirectOutput(DISCARD);
        var environment = command.environment();
        environment.keySet().retainAll(List.of("HOME", "PATH", "CODEX_HOME", "LANG", "XDG_RUNTIME_DIR",
            "DBUS_SESSION_BUS_ADDRESS", "SSL_CERT_FILE", "SSL_CERT_DIR"));
        try {
            Process process = command.start();
            var summary = new CodexSummary();
            Thread reader = Thread.startVirtualThread(() -> {
                try (var stream = process.errorReader(UTF_8)) {
                    String line;
                    while ((line = stream.readLine()) != null) summary.accept(line);
                } catch (IOException ignored) {
                    // A terminated process can close the pipe before the footer arrives.
                }
            });
            try {
                try (var input = process.getOutputStream()) {
                    input.write(prompt);
                }
                boolean finished = process.waitFor(120, TimeUnit.SECONDS);
                if (!finished) process.destroyForcibly().waitFor();
                reader.join();
                String error = null;
                if (!finished) error = "timeout";
                else if (process.exitValue() != 0) error = "provider_exit";
                else if (!Files.exists(answer)) error = "empty_reply";
                String text = error == null ? Files.readString(answer).strip() : null;
                return new ModelReply(text, summary.model(), summary.tokens(), error);
            } finally {
                if (process.isAlive()) process.destroyForcibly();
            }
        } finally {
            Files.deleteIfExists(answer);
            Files.deleteIfExists(directory);
        }
    }
}
