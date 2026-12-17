package lab.migration.app;

import lab.migration.rules.CountryRule;
import org.junit.jupiter.api.*;

class CountryRuleTest {
    @Test
    void contract() {
        Assertions.assertEquals("DE", CountryRule.apply("D"));
        Assertions.assertEquals("AT", CountryRule.apply("A"));
    }
}
