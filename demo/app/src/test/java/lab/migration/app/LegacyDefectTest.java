package lab.migration.app;

import lab.migration.storage.Policy;
import java.math.BigDecimal;
import lab.migration.rules.*;
import org.junit.jupiter.api.*;

class LegacyDefectTest {
    @Test
    void deliberatelyWrongLegacyRuleCannotReplaceCurrentRule() {
        Policy p = new Policy();
        p.setInstallment(new BigDecimal("400.00"));
        p.setPaymentsPerYear(1);
        Assertions.assertTrue(new LegacyRate().flag(p));
        Assertions.assertFalse(ReviewRequiredRule.apply("ACTIVE",
                AnnualPremiumRule.apply(p.getInstallment(), p.getPaymentsPerYear())));
    }
}
