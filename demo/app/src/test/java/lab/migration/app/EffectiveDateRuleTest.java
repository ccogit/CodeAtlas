package lab.migration.app;

import lab.migration.rules.EffectiveDateRule;
import org.junit.jupiter.api.*;
import java.time.LocalDate;

class EffectiveDateRuleTest {
    @Test
    void contract() {
        Assertions.assertEquals(LocalDate.of(2024,2,29), EffectiveDateRule.apply("20240229"));
        Assertions.assertEquals(LocalDate.of(2000,1,1), EffectiveDateRule.apply("20000101"));
    }
}
