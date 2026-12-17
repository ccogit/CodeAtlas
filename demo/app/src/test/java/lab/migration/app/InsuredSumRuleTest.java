package lab.migration.app;

import lab.migration.rules.InsuredSumRule;
import org.junit.jupiter.api.*;
import java.math.BigDecimal;

class InsuredSumRuleTest {
    @Test
    void contract() {
        Assertions.assertEquals(new BigDecimal("50000.00"), InsuredSumRule.apply("5000000"));
        Assertions.assertEquals(new BigDecimal("0.00"), InsuredSumRule.apply("0"));
    }
}
