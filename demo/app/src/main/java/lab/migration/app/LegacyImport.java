package lab.migration.app;

import lab.migration.storage.*;
import lab.migration.domain.HostPolicy;

/** Negative control: direct write bypasses the policy checks and outbox. Never called. */
public class LegacyImport {
    public void bypass(HostPolicy input, PolicyRepository repository) {
        Policy target = new Policy();
        target.setPolicyNumber(input.contractNo());
        repository.save(target);
    }
}
