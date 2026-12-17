package lab.migration.processing;

import lab.migration.storage.*;
import lab.migration.events.OutboxFactory;
import org.springframework.batch.item.*;
import org.springframework.stereotype.Component;

@Component
public class PolicyWriter implements ItemWriter<MappedPolicy> {
    private final VertragRepository vertraege;
    private final OutboxRepository outbox;
    private final OutboxFactory factory = new OutboxFactory();

    public PolicyWriter(VertragRepository vertraege, OutboxRepository outbox) {
        this.vertraege = vertraege;
        this.outbox = outbox;
    }
    public void write(Chunk<? extends MappedPolicy> chunk) {
        for (MappedPolicy item : chunk) {
            vertraege.save(item.vertrag());
            outbox.save(factory.pending(item.event()));
        }
    }
}
