package lab.migration.app;

import lab.migration.rules.RevisionRule;
import org.junit.jupiter.api.*;

class RevisionRuleTest {
    @Test
    void contract() {
        Assertions.assertEquals(1L, RevisionRule.apply("0001"));
        Assertions.assertEquals(0L, RevisionRule.apply("0000"));
    }
}
