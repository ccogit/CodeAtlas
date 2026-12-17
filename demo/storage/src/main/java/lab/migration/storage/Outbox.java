package lab.migration.storage;

import jakarta.persistence.*;

@Entity
@Table(name="migration_outbox")
public class Outbox {
    @Id
    @Column(name = "event_id")
    private String eventId;

    @Column(name = "payload")
    private String payload;

    @Column(name = "policy_number")
    private String policyNumber;

    @Column(name = "sent")
    private boolean sent;

    public String getEventId() { return eventId; }
    public void setEventId(String value) { this.eventId = value; }
    public String getPayload() { return payload; }
    public void setPayload(String value) { this.payload = value; }
    public String getPolicyNumber() { return policyNumber; }
    public void setPolicyNumber(String value) { this.policyNumber = value; }
    public boolean getSent() { return sent; }
    public void setSent(boolean value) { this.sent = value; }
}
