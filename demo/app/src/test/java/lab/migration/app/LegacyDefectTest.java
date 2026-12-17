package lab.migration.app;

import lab.migration.storage.*;
import java.math.BigDecimal;
import lab.migration.rules.*;
import org.junit.jupiter.api.*;

class LegacyDefectTest {
    @Test
    void deliberatelyWrongLegacyRuleCannotReplaceCurrentRule() {
        Beitrag beitrag = new Beitrag();
        Vertrag vertrag = new Vertrag();
        vertrag.setBeitrag(beitrag);
        beitrag.setInstallment(new BigDecimal("400.00"));
        beitrag.setPaymentsPerYear(1);
        Assertions.assertTrue(new LegacyRate().flag(vertrag));
        Assertions.assertFalse(ReviewRequiredRule.apply("ACTIVE",
                AnnualPremiumRule.apply(beitrag.getInstallment(), beitrag.getPaymentsPerYear())));
    }
}
