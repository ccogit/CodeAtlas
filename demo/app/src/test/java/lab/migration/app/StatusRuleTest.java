package lab.migration.app;

import lab.migration.rules.StatusRule;
import org.junit.jupiter.api.*;

class StatusRuleTest {
    @Test
    void contract() {
        Assertions.assertEquals("PAUSED", StatusRule.apply("R"));
        Assertions.assertEquals("CANCELLED", StatusRule.apply("S"));
    }
}
