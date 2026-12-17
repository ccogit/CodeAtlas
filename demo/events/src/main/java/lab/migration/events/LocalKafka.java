package lab.migration.events;

import org.springframework.stereotype.Component;
import org.apache.kafka.clients.producer.*;
import org.apache.kafka.common.serialization.StringSerializer;

@Component
public class LocalKafka implements EventSink {
    private final MockProducer<String, String> kafka =
            new MockProducer<>(true, new StringSerializer(), new StringSerializer());
    private long delivered;

    public synchronized void send(String key, String payload) {
        try {
            kafka.send(new ProducerRecord<>("policy.migrated", key, payload)).get();
            delivered++;
            // Avoid retaining the complete portfolio in the simulated broker.
            kafka.clear();
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException(ex);
        } catch (java.util.concurrent.ExecutionException ex) {
            throw new IllegalStateException(ex);
        }
    }
    public synchronized long delivered() { return delivered; }
}
