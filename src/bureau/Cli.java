package bureau;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

public class Cli {
    public static void main(String[] args) throws InterruptedException {
        if (args.length != 1 || !args[0].equals("whoami")) {
            System.err.println("Usage: ./bureau whoami");
            System.exit(1);
        }
        try {
            System.out.println(whoami(8765, System.getenv("BUREAU_TOKEN")));
        } catch (IOException e) {
            System.err.println(e instanceof java.net.ConnectException ? "Cannot reach Bureau on port 8765" : e.getMessage());
            System.exit(1);
        }
    }

    static String whoami(int port, String token) throws IOException, InterruptedException {
        if (token == null || token.isBlank()) throw new IOException("Set BUREAU_TOKEN");
        var request = HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + "/api/v1/me"))
            .timeout(Duration.ofSeconds(5)).header("Authorization", "Bearer " + token).build();
        var response = HttpClient.newHttpClient().send(request, HttpResponse.BodyHandlers.ofString());
        if (response.statusCode() != 200) throw new IOException("HTTP " + response.statusCode());
        return response.body();
    }
}
