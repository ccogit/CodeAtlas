package lab.migration.storage;

import jakarta.persistence.*;
import java.math.BigDecimal;

/** Versicherungssumme mit der zugehörigen Selbstbeteiligung. */
@Entity
@Table(name="deckung")
public class Deckung {
    /** Technischer Schlüssel, kein migriertes Attribut. */
    @Id
    @GeneratedValue
    private Long id;

    @Column(name = "insured_sum")
    private BigDecimal insuredSum;

    @OneToOne(cascade = CascadeType.ALL, orphanRemoval = true, optional = false)
    @JoinColumn(name = "selbstbeteiligung_id")
    private Selbstbeteiligung selbstbeteiligung;

    public BigDecimal getInsuredSum() { return insuredSum; }
    public void setInsuredSum(BigDecimal value) { this.insuredSum = value; }
    public Selbstbeteiligung getSelbstbeteiligung() { return selbstbeteiligung; }
    public void setSelbstbeteiligung(Selbstbeteiligung value) { this.selbstbeteiligung = value; }
}
