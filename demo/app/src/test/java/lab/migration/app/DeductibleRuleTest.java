package lab.migration.app;

import lab.migration.rules.DeductibleRule;
import org.junit.jupiter.api.*;
import java.math.BigDecimal;

class DeductibleRuleTest {
    @Test
    void contract() {
        Assertions.assertEquals(new BigDecimal("0.00"), DeductibleRule.apply(""));
        Assertions.assertEquals(new BigDecimal("0.05"), DeductibleRule.apply("5"));
    }
}
