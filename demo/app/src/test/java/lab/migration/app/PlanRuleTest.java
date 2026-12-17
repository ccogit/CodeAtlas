package lab.migration.app;

import lab.migration.rules.PlanRule;
import org.junit.jupiter.api.*;

class PlanRuleTest {
    @Test
    void contract() {
        Assertions.assertEquals("HOME-B", PlanRule.apply("HOME", " b "));
        Assertions.assertEquals("MOTOR-K1", PlanRule.apply("MOTOR", "k1"));
    }
}
