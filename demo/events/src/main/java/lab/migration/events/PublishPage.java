package lab.migration.events;

import lab.migration.storage.*;
import org.springframework.stereotype.Service;

@Service
public class PublishPage {
    private final OutboxRepository outbox;
    private final EventSink sink;
    public PublishPage(OutboxRepository outbox, EventSink sink) {
        this.outbox = outbox;
        this.sink = sink;
    }
    public int send() {
        var pending = outbox.findTop100BySentFalseOrderByEventIdAsc();
        for (Outbox row : pending) {
            sink.send(row.getEventId(), row.getPayload());
            row.setSent(true);
        }
        return pending.size();
    }
}
