package lab.migration.rules;

import lab.migration.domain.BadRecord;

/** A → ACTIVE, S → CANCELLED, R → PAUSED. */
public final class StatusRule {
    private StatusRule() {}
    public static String apply(String raw) {
        return switch (raw) {
            case "A" -> "ACTIVE";
            case "S" -> "CANCELLED";
            case "R" -> "PAUSED";
            default -> throw new BadRecord("UNKNOWN_STATUS");
        };
    }
}
