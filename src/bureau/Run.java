package bureau;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;

record Attempt(String step, String state, String evidence) {}

record Run(String id, String ticket, int loopVersion, String suggestion, List<Attempt> attempts,
           String skill, int rank, int requiredRank, String reviewDue, String tool,
           double minimumSuccess) {

    Decision decide(LocalDate date, List<Option> options) {
        if (rank < requiredRank) {
            return Decision.practice(skill + " — rank " + rank + " requires " + requiredRank);
        }
        if (!date.isBefore(LocalDate.parse(reviewDue))) {
            return Decision.practice(skill + " — review due " + reviewDue);
        }
        var candidates = options.stream().map(option -> option.evaluate(tool, minimumSuccess)).toList();
        return candidates.stream()
            .filter(candidate -> candidate.expectedPence() != null)
            .min(Comparator.comparing(Candidate::expectedPence))
            .map(best -> new Decision(best.name(), "lowest expected completion cost", candidates))
            .orElseGet(() -> new Decision(null, "Hold — no eligible option", candidates));
    }
}

record Decision(String model, String reason, List<Candidate> candidates) {
    static Decision practice(String reason) {
        return new Decision(null, "You take this one — " + reason, List.of());
    }
}

record Candidate(String name, BigDecimal expectedPence, String reason) {}

record Option(String name, List<String> tools, int pricePence, double failureRisk, int recoveryPence) {
    Candidate evaluate(String tool, double minimumSuccess) {
        if (!tools.contains(tool)) {
            return new Candidate(name, null, "missing tool " + tool);
        }
        var risk = BigDecimal.valueOf(failureRisk);
        if (BigDecimal.ONE.subtract(risk).compareTo(BigDecimal.valueOf(minimumSuccess)) < 0) {
            return new Candidate(name, null, "below success threshold " + minimumSuccess);
        }
        var expected = BigDecimal.valueOf(pricePence).add(risk.multiply(BigDecimal.valueOf(recoveryPence)));
        String calculation = pricePence + "p + " + risk + " × " + recoveryPence + "p";
        return new Candidate(name, expected, calculation);
    }
}
