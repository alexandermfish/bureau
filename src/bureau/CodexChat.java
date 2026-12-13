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
    public String reply(byte[] prompt) throws IOException, InterruptedException {
        var directory = Files.createTempDirectory("bureau-turn-");
        var answer = directory.resolve("reply.txt");
        var command = new ProcessBuilder("codex", "exec", "--ephemeral", "--ignore-user-config",
            "--skip-git-repo-check", "--sandbox", "read-only", "-c", "forced_login_method=\"chatgpt\"",
            "--disable", "shell_tool", "--disable", "apps", "--disable", "plugins",
            "--disable", "multi_agent", "-c", "web_search=\"disabled\"",
            "--output-last-message", answer.toString(), "-");
        command.directory(directory.toFile()).redirectOutput(DISCARD).redirectError(DISCARD);
        var environment = command.environment();
        environment.keySet().retainAll(List.of("HOME", "PATH", "CODEX_HOME", "LANG", "XDG_RUNTIME_DIR",
            "DBUS_SESSION_BUS_ADDRESS", "SSL_CERT_FILE", "SSL_CERT_DIR"));
        try {
            Process process = command.start();
            try {
                try (var input = process.getOutputStream()) {
                    input.write(prompt);
                }
                if (!process.waitFor(120, TimeUnit.SECONDS) || process.exitValue() != 0) {
                    throw new IOException("Codex could not complete the turn");
                }
                return Files.readString(answer).strip();
            } finally {
                if (process.isAlive()) process.destroyForcibly();
            }
        } finally {
            Files.deleteIfExists(answer);
            Files.deleteIfExists(directory);
        }
    }
}
