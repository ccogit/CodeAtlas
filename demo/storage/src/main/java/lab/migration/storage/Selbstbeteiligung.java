package lab.migration.storage;

import jakarta.persistence.*;
import java.math.BigDecimal;

/** Abzug je Schaden. */
@Entity
@Table(name="selbstbeteiligung")
public class Selbstbeteiligung {
    /** Technischer Schlüssel, kein migriertes Attribut. */
    @Id
    @GeneratedValue
    private Long id;

    @Column(name = "deductible")
    private BigDecimal deductible;

    public BigDecimal getDeductible() { return deductible; }
    public void setDeductible(BigDecimal value) { this.deductible = value; }
}
