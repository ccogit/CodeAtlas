package lab.migration.storage;

import jakarta.persistence.*;
import org.hibernate.annotations.Fetch;
import org.hibernate.annotations.FetchMode;
import java.util.*;

/** Versichertes Risiko mit seinen Deckungen. */
@Entity
@Table(name="risiko")
public class Risiko {
    /** Technischer Schlüssel, kein migriertes Attribut. */
    @Id
    @GeneratedValue
    private Long id;

    @Column(name = "risk_number")
    private long riskNumber;

    @Column(name = "postal_code")
    private String postalCode;

    @Column(name = "country")
    private String country;

    @OneToMany(cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
    @Fetch(FetchMode.SUBSELECT)
    @JoinColumn(name = "risiko_id", nullable = false)
    @OrderBy("coverageType")
    private List<Deckung> deckungen = new ArrayList<>();

    public long getRiskNumber() { return riskNumber; }
    public void setRiskNumber(long value) { this.riskNumber = value; }
    public String getPostalCode() { return postalCode; }
    public void setPostalCode(String value) { this.postalCode = value; }
    public String getCountry() { return country; }
    public void setCountry(String value) { this.country = value; }
    public List<Deckung> getDeckungen() { return deckungen; }
    public void setDeckungen(List<Deckung> value) { this.deckungen = value; }
}
