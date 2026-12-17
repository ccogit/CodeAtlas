package lab.migration.storage;

import jakarta.persistence.*;

/** Versichertes Risiko mit seiner Deckung. */
@Entity
@Table(name="risiko")
public class Risiko {
    /** Technischer Schlüssel, kein migriertes Attribut. */
    @Id
    @GeneratedValue
    private Long id;

    @Column(name = "postal_code")
    private String postalCode;

    @Column(name = "country")
    private String country;

    @OneToOne(cascade = CascadeType.ALL, orphanRemoval = true, optional = false)
    @JoinColumn(name = "deckung_id")
    private Deckung deckung;

    public String getPostalCode() { return postalCode; }
    public void setPostalCode(String value) { this.postalCode = value; }
    public String getCountry() { return country; }
    public void setCountry(String value) { this.country = value; }
    public Deckung getDeckung() { return deckung; }
    public void setDeckung(Deckung value) { this.deckung = value; }
}
