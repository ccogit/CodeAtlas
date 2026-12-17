package lab.migration.rules;

import java.math.BigDecimal;

/** Leer → 0.00, sonst Cent → Dezimalbetrag. */
public final class DeductibleRule {
    private DeductibleRule() {}
    public static BigDecimal apply(String raw) {
        return raw.isBlank() ? new BigDecimal("0.00") : Conversions.cents(raw);
    }
}
