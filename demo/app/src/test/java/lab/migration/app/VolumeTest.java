package lab.migration.app;

import lab.migration.domain.*;
import lab.migration.mapping.PolicyAssembler;
import lab.migration.host.*;
import lab.migration.job.Reconciliation;
import java.nio.file.*;
import org.junit.jupiter.api.*;

class VolumeTest {
    @Test
    void syntheticContractsAreUniqueAndValid(@org.junit.jupiter.api.io.TempDir Path folder) throws Exception {
        Path path = folder.resolve("portfolio.csv");
        new VolumeGenerator().write(path, 120);
        var decoder = new HostDecoder();
        var mapper = new PolicyAssembler();
        try (var lines = Files.lines(path)) {
            Assertions.assertEquals(120, lines.skip(1).map(decoder::decode).map(mapper::map)
                    .map(vertrag -> vertrag.getPolicyNumber()).distinct().count());
        }
        Assertions.assertThrows(FileAlreadyExistsException.class, () -> new VolumeGenerator().write(path, 10));
    }
    @Test
    void reconciliationDetectsCollapsedKeys() {
        var counts = new MigrationCounts(2, 2, 0, 0, 0);
        var mismatch = new RunSummary("COMPLETED", counts, 1, 0, 1);
        Assertions.assertThrows(IllegalStateException.class, () -> new Reconciliation().verify(mismatch));
    }
}
