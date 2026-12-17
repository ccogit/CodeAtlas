package lab.migration.storage;

import jakarta.persistence.*;

/** Versicherungsnehmer und Vermittler des Vertrags. */
@Entity
@Table(name="partner")
public class Partner {
    /** Technischer Schlüssel, kein migriertes Attribut. */
    @Id
    @GeneratedValue
    private Long id;

    @Column(name = "holder_id")
    private String holderId;

    @Column(name = "broker_id")
    private String brokerId;

    public String getHolderId() { return holderId; }
    public void setHolderId(String value) { this.holderId = value; }
    public String getBrokerId() { return brokerId; }
    public void setBrokerId(String value) { this.brokerId = value; }
}
