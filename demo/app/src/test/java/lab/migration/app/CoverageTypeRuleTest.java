package lab.migration.app;

import lab.migration.domain.BadRecord;
import lab.migration.rules.CoverageTypeRule;
import org.junit.jupiter.api.*;

class CoverageTypeRuleTest {
    @Test
    void contract() {
        Assertions.assertEquals("LIABILITY", CoverageTypeRule.apply("HP"));
        Assertions.assertEquals("CONTENTS", CoverageTypeRule.apply("HR"));
        Assertions.assertThrows(BadRecord.class, () -> CoverageTypeRule.apply("??"));
    }
}
