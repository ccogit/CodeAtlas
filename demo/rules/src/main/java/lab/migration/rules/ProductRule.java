package lab.migration.rules;

import lab.migration.domain.BadRecord;

/** 01 → MOTOR, 02 → HOME, 03 → LIABILITY. */
public final class ProductRule {
    private ProductRule() {}
    public static String apply(String raw) {
        return switch (raw) {
            case "01" -> "MOTOR";
            case "02" -> "HOME";
            case "03" -> "LIABILITY";
            default -> throw new BadRecord("UNKNOWN_PRODUCT");
        };
    }
}
