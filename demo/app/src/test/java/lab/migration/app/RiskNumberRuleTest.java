package lab.migration.app;

import lab.migration.rules.RiskNumberRule;
import org.junit.jupiter.api.*;

class RiskNumberRuleTest {
    @Test
    void contract() {
        Assertions.assertEquals(1L, RiskNumberRule.apply("001"));
        Assertions.assertEquals(12L, RiskNumberRule.apply("012"));
    }
}
