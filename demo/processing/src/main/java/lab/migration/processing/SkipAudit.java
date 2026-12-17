package lab.migration.processing;

import lab.migration.domain.*;
import lab.migration.storage.RejectStore;
import org.springframework.batch.core.SkipListener;
import org.springframework.stereotype.Component;

@Component
public class SkipAudit implements SkipListener<HostLine, MappedPolicy> {
    private final RejectStore store;
    public SkipAudit(RejectStore store) { this.store = store; }

    public void onSkipInProcess(HostLine item, Throwable cause) {
        store.record(new RejectedPolicy(item.line(), item.policy().vertrag().contractNo(), cause.getMessage()));
    }
}
