package lab.migration.app;

import org.junit.jupiter.api.*;
import lab.migration.domain.BadRecord;
import lab.migration.rules.*;
import java.time.LocalDate;

class NegativeCasesTest {
    @Test
    void invalidDatesAndAmounts() {
        Assertions.assertThrows(BadRecord.class, () -> EffectiveDateRule.apply("20230229"));
        Assertions.assertThrows(BadRecord.class, () -> InstallmentRule.apply("-5"));
        Assertions.assertThrows(BadRecord.class, () -> new DateWindow().validate(
                LocalDate.of(2025,1,2), LocalDate.of(2025,1,1)));
        Assertions.assertThrows(BadRecord.class, () -> PaymentsPerYearRule.apply("T"));
    }
}
