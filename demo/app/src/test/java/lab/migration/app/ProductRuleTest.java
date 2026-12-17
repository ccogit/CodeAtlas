package lab.migration.app;

import lab.migration.rules.ProductRule;
import org.junit.jupiter.api.*;

class ProductRuleTest {
    @Test
    void contract() {
        Assertions.assertEquals("HOME", ProductRule.apply("02"));
        Assertions.assertEquals("LIABILITY", ProductRule.apply("03"));
    }
}
