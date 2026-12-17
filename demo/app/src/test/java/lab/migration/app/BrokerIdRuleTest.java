package lab.migration.app;

import lab.migration.rules.BrokerIdRule;
import org.junit.jupiter.api.*;

class BrokerIdRuleTest {
    @Test
    void contract() {
        Assertions.assertEquals(null, BrokerIdRule.apply("000000"));
        Assertions.assertEquals("AG-000123", BrokerIdRule.apply("000123"));
    }
}
