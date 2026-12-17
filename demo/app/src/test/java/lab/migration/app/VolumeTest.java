package lab.migration.app;

import lab.migration.domain.*;
import lab.migration.mapping.PolicyAssembler;
import lab.migration.host.*;
import lab.migration.job.Reconciliation;
import org.springframework.batch.item.ExecutionContext;
import java.nio.file.*;
import java.util.HashSet;
import org.junit.jupiter.api.*;

class VolumeTest {
    @Test
    void syntheticContractsAreUniqueAndValid(@org.junit.jupiter.api.io.TempDir Path folder) throws Exception {
        Path path = folder.resolve("portfolio.csv");
        new VolumeGenerator().write(path, 120);
        var reader = new HostReaderFactory().create(path.toString());
        var mapper = new PolicyAssembler();
        var numbers = new HashSet<String>();
        int risks = 0;
        reader.open(new ExecutionContext());
        for (HostLine row = reader.read(); row != null; row = reader.read()) {
            var vertrag = mapper.map(row.policy());
            numbers.add(vertrag.getPolicyNumber());
            risks += vertrag.getRisiken().size();
        }
        reader.close();
        Assertions.assertEquals(120, numbers.size());
        Assertions.assertEquals(240, risks);
        Assertions.assertThrows(FileAlreadyExistsException.class, () -> new VolumeGenerator().write(path, 10));
    }
    @Test
    void reconciliationDetectsCollapsedKeys() {
        var counts = new MigrationCounts(2, 2, 0, 0, 0);
        var mismatch = new RunSummary("COMPLETED", counts, 1, 0, 1);
        Assertions.assertThrows(IllegalStateException.class, () -> new Reconciliation().verify(mismatch));
    }
}
