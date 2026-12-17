package lab.migration.rules;

import java.math.BigDecimal;

/** Deckungssumme in Cent → Dezimalbetrag. */
public final class InsuredSumRule {
    private InsuredSumRule() {}
    public static BigDecimal apply(String raw) {
        return Conversions.cents(raw);
    }
}
