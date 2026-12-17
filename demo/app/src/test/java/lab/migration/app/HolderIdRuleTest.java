package lab.migration.app;

import lab.migration.rules.HolderIdRule;
import org.junit.jupiter.api.*;

class HolderIdRuleTest {
    @Test
    void contract() {
        Assertions.assertEquals("PH-00001", HolderIdRule.apply(" 00001 "));
        Assertions.assertEquals("PH-00100", HolderIdRule.apply("00100"));
    }
}
