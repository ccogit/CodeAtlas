package lab.migration.rules;

import java.math.BigDecimal;

/** Aktiv und Jahresbeitrag ab 2500.00 in Vertragswährung. */
public final class ReviewRequiredRule {
    private ReviewRequiredRule() {}
    public static boolean apply(String status, BigDecimal annual) {
        return "ACTIVE".equals(status) && annual.compareTo(new BigDecimal("2500.00")) >= 0;
    }
}
