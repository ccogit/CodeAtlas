package lab.migration.rules;

import java.math.BigDecimal;

/** Ganzzahl in Cent, Dezimalpunkt um zwei Stellen nach links. */
public final class InstallmentRule {
    private InstallmentRule() {}
    public static BigDecimal apply(String raw) {
        return Conversions.cents(raw);
    }
}
