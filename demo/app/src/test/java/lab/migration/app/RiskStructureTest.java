package lab.migration.app;

import lab.migration.domain.*;
import lab.migration.mapping.PolicyAssembler;
import org.junit.jupiter.api.*;
import java.util.List;

class RiskStructureTest {
    private static HostDeckung cover(String code, String sum, String excess) {
        return new HostDeckung(code, sum, new HostSelbstbeteiligung(excess));
    }
    private static HostRisiko risk(String number, HostDeckung... covers) {
        return new HostRisiko(number, "01234", "D", List.of(covers));
    }
    private static void rejected(String reason, HostRisiko... risks) {
        var row = new HostPolicy(new HostVertrag("1", "01", "k1", "20240101", "99991231", "A"),
                new HostVorgang("1"), new HostPartner("1", ""), new HostBeitrag("100", "M", ""), List.of(risks));
        var error = Assertions.assertThrows(BadRecord.class, () -> new PolicyAssembler().map(row));
        Assertions.assertEquals(reason, error.getMessage());
    }
    @Test
    void incompleteOrAmbiguousContractsAreRejected() {
        var valid = cover("HP", "100", "0");
        rejected("MISSING_RISK");
        rejected("MISSING_COVERAGE", risk("1", valid), risk("2"));
        rejected("DUPLICATE_RISK", risk("1", valid), risk("001", valid));
        rejected("DUPLICATE_COVERAGE", risk("1", valid, valid));
        rejected("EXCESS_OVER_SUM", risk("1", valid), risk("2", valid, cover("TK", "100", "101")));
    }
}
