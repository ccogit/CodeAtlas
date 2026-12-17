package lab.migration.storage;

import jakarta.persistence.*;

/** Bearbeitungsstand des Vertrags. */
@Entity
@Table(name="vorgang")
public class Vorgang {
    /** Technischer Schlüssel, kein migriertes Attribut. */
    @Id
    @GeneratedValue
    private Long id;

    @Column(name = "revision")
    private long revision;

    @Column(name = "review_required")
    private boolean reviewRequired;

    public long getRevision() { return revision; }
    public void setRevision(long value) { this.revision = value; }
    public boolean getReviewRequired() { return reviewRequired; }
    public void setReviewRequired(boolean value) { this.reviewRequired = value; }
}
