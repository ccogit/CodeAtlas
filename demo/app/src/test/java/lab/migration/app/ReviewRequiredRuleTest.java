package lab.migration.app;

import lab.migration.rules.ReviewRequiredRule;
import org.junit.jupiter.api.*;
import java.math.BigDecimal;

class ReviewRequiredRuleTest {
    @Test
    void contract() {
        Assertions.assertEquals(true, ReviewRequiredRule.apply("ACTIVE", new BigDecimal("2500.00")));
        Assertions.assertEquals(false, ReviewRequiredRule.apply("PAUSED", new BigDecimal("2500.00")));
    }
}
