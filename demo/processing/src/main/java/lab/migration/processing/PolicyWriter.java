package lab.migration.processing;

import lab.migration.storage.*;
import lab.migration.events.OutboxFactory;
import org.springframework.batch.item.*;
import org.springframework.stereotype.Component;

@Component
public class PolicyWriter implements ItemWriter<MappedPolicy> {
    private final PolicyRepository policies;
    private final OutboxRepository outbox;
    private final OutboxFactory factory = new OutboxFactory();

    public PolicyWriter(PolicyRepository policies, OutboxRepository outbox) {
        this.policies = policies;
        this.outbox = outbox;
    }
    public void write(Chunk<? extends MappedPolicy> chunk) {
        for (MappedPolicy item : chunk) {
            policies.save(item.policy());
            outbox.save(factory.pending(item.event()));
        }
    }
}
