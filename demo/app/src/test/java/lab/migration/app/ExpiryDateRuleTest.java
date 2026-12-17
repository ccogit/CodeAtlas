package lab.migration.app;

import lab.migration.rules.ExpiryDateRule;
import org.junit.jupiter.api.*;

class ExpiryDateRuleTest {
    @Test
    void contract() {
        Assertions.assertEquals(null, ExpiryDateRule.apply("99991231"));
        Assertions.assertEquals(null, ExpiryDateRule.apply("00000000"));
    }
}
