package lab.migration.rules;

import lab.migration.domain.BadRecord;

/** HP → LIABILITY, TK → PARTIAL, VK → FULL, HR → CONTENTS, GL → GLASS. */
public final class CoverageTypeRule {
    private CoverageTypeRule() {}
    public static String apply(String raw) {
        return switch (raw) {
            case "HP" -> "LIABILITY";
            case "TK" -> "PARTIAL";
            case "VK" -> "FULL";
            case "HR" -> "CONTENTS";
            case "GL" -> "GLASS";
            default -> throw new BadRecord("UNKNOWN_COVERAGE");
        };
    }
}
