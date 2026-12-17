package lab.migration.app;

import lab.migration.rules.InstallmentRule;
import org.junit.jupiter.api.*;
import java.math.BigDecimal;

class InstallmentRuleTest {
    @Test
    void contract() {
        Assertions.assertEquals(new BigDecimal("0.01"), InstallmentRule.apply("0001"));
        Assertions.assertEquals(new BigDecimal("123.45"), InstallmentRule.apply("12345"));
    }
}
