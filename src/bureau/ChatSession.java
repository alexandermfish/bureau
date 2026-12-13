package bureau;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;

final class ChatSession {
    static void login() throws IOException, InterruptedException {
        String token = System.getenv("BUREAU_TOKEN");
        if (token == null && System.console() != null) {
            char[] password = System.console().readPassword("Bureau token: ");
            if (password == null) return;
            token = new String(password);
            java.util.Arrays.fill(password, ' ');
        }
        var client = new Cli(8765, token);
        System.out.println("Signed in as " + client.query("whoami"));
        System.out.println("/new   /list   /open ID   /quit");
        var input = new BufferedReader(new InputStreamReader(System.in));
        String id = null;
        while (true) {
            System.out.print("> ");
            String line = input.readLine();
            if (line == null || line.equals("/quit")) return;
            if (line.isBlank()) continue;
            try {
                if (line.equals("/list")) {
                    System.out.println(client.query("recent"));
                } else if (line.startsWith("/open ")) {
                    String selected = line.substring(6).strip();
                    System.out.println(client.query("history", selected));
                    id = selected;
                } else if (line.startsWith("/") && !line.equals("/new")) {
                    System.out.println("/new   /list   /open ID   /quit");
                } else {
                    if (id == null || line.equals("/new")) {
                        id = client.query("new");
                        System.out.println("Conversation " + id);
                    }
                    if (!line.equals("/new")) System.out.println(client.query("say", id, line));
                }
            } catch (IOException | IllegalArgumentException e) {
                System.err.println(e.getMessage());
            }
        }
    }
}
