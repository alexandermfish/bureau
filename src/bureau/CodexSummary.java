package bureau;

import java.util.regex.Pattern;

// codex exec 0.177.4 reports the session model only in its non-JSON header.
final class CodexSummary {
    private static final Pattern MODEL = Pattern.compile("model: ([A-Za-z0-9._:/-]+)");
    private static final Pattern REROUTE = Pattern.compile("model rerouted: (\\S+) -> ([A-Za-z0-9._:/-]+)");
    private boolean header;
    private boolean beforeReply = true;
    private boolean usageLine;
    private String model;
    private Long tokens;

    void accept(String line) {
        if (line.startsWith("OpenAI Codex v") && beforeReply) header = true;
        if (line.equals("user")) header = false;
        if (line.equals("codex")) beforeReply = false;
        if (header) {
            var match = MODEL.matcher(line);
            if (match.matches()) model = match.group(1);
        }
        if (beforeReply && line.startsWith("model rerouted:")) {
            var reroute = REROUTE.matcher(line);
            if (reroute.matches() && reroute.group(1).equals(model)) model = reroute.group(2);
        }
        // Only the final two non-blank lines can be the usage footer.
        if (line.isBlank()) return;
        tokens = null;
        if (usageLine && line.matches("[0-9,]{1,18}")) {
            String digits = line.replace(",", "");
            if (!digits.isEmpty()) tokens = Long.parseLong(digits);
        }
        usageLine = line.equals("tokens used");
    }

    String model() { return model; }
    Long tokens() { return tokens; }
}
