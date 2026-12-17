package lab.migration.rules;

import lab.migration.domain.BadRecord;

/** D → DE, A → AT, CH → CH. */
public final class CountryRule {
    private CountryRule() {}
    public static String apply(String raw) {
        return switch (raw) {
            case "D" -> "DE";
            case "A" -> "AT";
            case "CH" -> "CH";
            default -> throw new BadRecord("UNKNOWN_COUNTRY");
        };
    }
}
