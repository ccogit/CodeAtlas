package lab.migration.app;

import lab.migration.rules.AnnualPremiumRule;
import org.junit.jupiter.api.*;
import java.math.BigDecimal;

class AnnualPremiumRuleTest {
    @Test
    void contract() {
        Assertions.assertEquals(new BigDecimal("1481.40"), AnnualPremiumRule.apply(new BigDecimal("123.45"), 12));
        Assertions.assertEquals(new BigDecimal("0.02"), AnnualPremiumRule.apply(new BigDecimal("0.01"), 2));
    }
}
