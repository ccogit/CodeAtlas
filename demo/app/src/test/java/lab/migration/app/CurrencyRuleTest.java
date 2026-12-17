package lab.migration.app;

import lab.migration.rules.CurrencyRule;
import org.junit.jupiter.api.*;

class CurrencyRuleTest {
    @Test
    void contract() {
        Assertions.assertEquals("EUR", CurrencyRule.apply(""));
        Assertions.assertEquals("CHF", CurrencyRule.apply(" chf "));
    }
}
