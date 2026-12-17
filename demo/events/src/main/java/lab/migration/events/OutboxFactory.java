package lab.migration.events;

import lab.migration.domain.PolicyEvent;
import lab.migration.storage.Outbox;

public class OutboxFactory {
    private final EventCodec codec = new EventCodec();
    private final EventKey key = new EventKey();
    public Outbox pending(PolicyEvent event) {
        Outbox row = new Outbox();
        row.setEventId(key.of(event));
        row.setPolicyNumber(event.policyNumber());
        row.setPayload(codec.encode(event));
        row.setSent(false);
        return row;
    }
}
