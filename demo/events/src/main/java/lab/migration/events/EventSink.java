package lab.migration.events;


public interface EventSink {
    void send(String key, String payload);
}
