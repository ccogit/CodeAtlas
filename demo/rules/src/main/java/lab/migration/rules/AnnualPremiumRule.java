package lab.migration.rules;

import java.math.BigDecimal;

/** Ratenbetrag × Zahlungen pro Jahr, ohne Rundungsverlust. */
public final class AnnualPremiumRule {
    private AnnualPremiumRule() {}
    public static BigDecimal apply(BigDecimal installment, int frequency) {
        return installment.multiply(BigDecimal.valueOf(frequency));
    }
}
