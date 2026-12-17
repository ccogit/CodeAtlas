package lab.migration.rules;

import lab.migration.domain.BadRecord;

/** M → 12, V → 4, H → 2, J → 1. */
public final class PaymentsPerYearRule {
    private PaymentsPerYearRule() {}
    public static int apply(String raw) {
        return switch (raw) {
            case "M" -> 12;
            case "V" -> 4;
            case "H" -> 2;
            case "J" -> 1;
            default -> throw new BadRecord("UNKNOWN_FREQUENCY");
        };
    }
}
