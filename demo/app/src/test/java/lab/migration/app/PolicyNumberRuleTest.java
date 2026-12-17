package lab.migration.app;

import lab.migration.rules.PolicyNumberRule;
import org.junit.jupiter.api.*;

class PolicyNumberRuleTest {
    @Test
    void contract() {
        Assertions.assertEquals("00AB12", PolicyNumberRule.apply(" 00-ab12 "));
        Assertions.assertEquals("001", PolicyNumberRule.apply("00-1"));
    }
}
