package lab.migration.app;

import lab.migration.rules.PaymentsPerYearRule;
import org.junit.jupiter.api.*;

class PaymentsPerYearRuleTest {
    @Test
    void contract() {
        Assertions.assertEquals(12, PaymentsPerYearRule.apply("M"));
        Assertions.assertEquals(4, PaymentsPerYearRule.apply("V"));
    }
}
