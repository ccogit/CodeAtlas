package lab.migration.app;

import lab.migration.rules.PostalCodeRule;
import org.junit.jupiter.api.*;

class PostalCodeRuleTest {
    @Test
    void contract() {
        Assertions.assertEquals("01234", PostalCodeRule.apply(" 01234 "));
        Assertions.assertEquals("00000", PostalCodeRule.apply("00000"));
    }
}
