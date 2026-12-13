package bureau;

import com.google.gson.Gson;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.HashMap;
import java.util.Arrays;
import java.util.stream.Collectors;

public class Cli {
    private final HttpClient client = HttpClient.newHttpClient();
    private final String endpoint;
    private final String token;

    Cli(int port, String token) {
        this.endpoint = "http://127.0.0.1:" + port;
        this.token = token;
    }

    public static void main(String[] args) {
        try {
            if (args.length == 1 && args[0].equals("login")) {
                ChatSession.login();
                return;
            }
            var cli = new Cli(8765, System.getenv("BUREAU_TOKEN"));
            System.out.println(cli.query(args));
        } catch (IOException | IllegalArgumentException e) {
            System.err.println(e instanceof java.net.ConnectException ? "Cannot reach Bureau on port 8765" : e.getMessage());
            System.exit(1);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            System.exit(1);
        }
    }

    String query(String... args) throws IOException, InterruptedException {
        if (token == null || token.isBlank()) {
            throw new IllegalArgumentException("Set BUREAU_TOKEN before querying Bureau");
        }
        var json = new Gson();
        if (args.length == 1) {
            return switch (args[0]) {
                case "whoami" -> request("/api/v1/me", null);
                case "new" -> request("/api/v1/chats", "{}");
                case "recent" -> Arrays.stream(json.fromJson(request("/api/v1/chats/recent", null), ChatSummary[].class))
                    .map(chat -> chat.label() + "  " + chat.id())
                    .collect(Collectors.joining("\n"));
                case "chats", "runs" -> {
                    String path = args[0].equals("runs") ? Server.RUNS : "/api/v1/chats";
                    yield String.join("\n", json.fromJson(request(path, null), String[].class));
                }
                default -> throw usage();
            };
        }
        if (args.length < 2 || !args[1].matches("[A-Za-z0-9_-]+")) throw usage();
        String chat = "/api/v1/chats/" + args[1];
        if (args.length == 3 && args[0].equals("say")) {
            return request(chat, json.toJson(new ChatController.Prompt(args[2])));
        }
        if (args.length == 2 && args[0].equals("history")) {
            return Arrays.stream(json.fromJson(request(chat, null), Message[].class))
                .map(message -> message.role() + ": " + message.content()).collect(Collectors.joining("\n"));
        }
        if (args.length == 2 && args[0].equals("run")) {
            return render(json.fromJson(request(Server.RUNS + "/" + args[1], null), Server.Report.class));
        }
        throw usage();
    }

    private IllegalArgumentException usage() {
        return new IllegalArgumentException("Usage: bureau login | whoami | new | chats | recent | history ID | say ID TEXT | runs | run ID");
    }

    private String request(String path, String body) throws IOException, InterruptedException {
        var request = HttpRequest.newBuilder(URI.create(endpoint + path)).timeout(Duration.ofSeconds(135))
            .header("Authorization", "Bearer " + token);
        if (body != null) {
            request.header("Content-Type", "application/json").POST(HttpRequest.BodyPublishers.ofString(body));
        }
        var response = client.send(request.build(), HttpResponse.BodyHandlers.ofString());
        if (response.statusCode() == 413) {
            throw new IOException("HTTP 413 — Shorten the message or start a fresh conversation with /new.");
        }
        if (response.statusCode() == 409) {
            throw new IOException("HTTP 409 — Wait for the current reply and reopen the conversation.");
        }
        if (response.statusCode() != 200) {
            throw new IOException("HTTP " + response.statusCode());
        }
        return response.body();
    }

    private static String render(Server.Report report) {
        var run = report.run();
        var lines = new StringBuilder("Recorded " + report.observedOn() + " · " + report.loop().id() + " v" + run.loopVersion());
        lines.append("\n").append(run.ticket());
        if (run.suggestion() != null) {
            lines.append("\nSuggestion: ").append(run.suggestion());
        }
        var counts = new HashMap<String, Integer>();
        for (var attempt : run.attempts()) {
            int number = counts.merge(attempt.step(), 1, Integer::sum);
            lines.append(attempt.state().equals("ready") ? "\nCurrent: " : "\n  ");
            lines.append(attempt.step()).append(" #").append(number).append(" · ").append(attempt.state());
            if (attempt.evidence() != null) {
                lines.append(" — ").append(attempt.evidence());
            }
        }
        var decision = report.decision();
        lines.append("\n");
        if (decision.model() != null) {
            lines.append("Recommend ").append(decision.model()).append(" — ");
        }
        lines.append(decision.reason());
        for (var candidate : decision.candidates()) {
            lines.append("\n  ").append(candidate.name()).append(" · ").append(candidate.reason());
            if (candidate.expectedPence() != null) {
                lines.append(" = ").append(candidate.expectedPence().stripTrailingZeros().toPlainString()).append("p");
            }
        }
        return lines.toString();
    }
}
