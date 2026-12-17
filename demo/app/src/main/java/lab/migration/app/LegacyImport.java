package lab.migration.app;

import lab.migration.storage.*;
import lab.migration.domain.HostPolicy;

/** Negative control: direct write bypasses the policy checks and outbox. Never called. */
public class LegacyImport {
    public void bypass(HostPolicy input, VertragRepository repository) {
        Vertrag target = new Vertrag();
        target.setPolicyNumber(input.vertrag().contractNo());
        repository.save(target);
    }
}
