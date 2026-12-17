package lab.migration.storage;

import jakarta.persistence.*;
import org.hibernate.annotations.Fetch;
import org.hibernate.annotations.FetchMode;
import java.time.LocalDate;
import java.util.*;

/** Wurzel des Zielmodells. Die übrigen Objekte werden mit dem Vertrag gespeichert. */
@Entity
@Table(name="vertrag")
public class Vertrag {
    @Id
    @Column(name = "policy_number")
    private String policyNumber;

    @Column(name = "product")
    private String product;

    @Column(name = "plan")
    private String plan;

    @Column(name = "effective_date")
    private LocalDate effectiveDate;

    @Column(name = "expiry_date")
    private LocalDate expiryDate;

    @Column(name = "status")
    private String status;

    @OneToOne(cascade = CascadeType.ALL, orphanRemoval = true, optional = false)
    @JoinColumn(name = "vorgang_id")
    private Vorgang vorgang;

    @OneToOne(cascade = CascadeType.ALL, orphanRemoval = true, optional = false)
    @JoinColumn(name = "partner_id")
    private Partner partner;

    @OneToMany(cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
    @Fetch(FetchMode.SUBSELECT)
    @JoinColumn(name = "policy_number", nullable = false)
    @OrderBy("riskNumber")
    private List<Risiko> risiken = new ArrayList<>();

    @OneToOne(cascade = CascadeType.ALL, orphanRemoval = true, optional = false)
    @JoinColumn(name = "beitrag_id")
    private Beitrag beitrag;

    public String getPolicyNumber() { return policyNumber; }
    public void setPolicyNumber(String value) { this.policyNumber = value; }
    public String getProduct() { return product; }
    public void setProduct(String value) { this.product = value; }
    public String getPlan() { return plan; }
    public void setPlan(String value) { this.plan = value; }
    public LocalDate getEffectiveDate() { return effectiveDate; }
    public void setEffectiveDate(LocalDate value) { this.effectiveDate = value; }
    public LocalDate getExpiryDate() { return expiryDate; }
    public void setExpiryDate(LocalDate value) { this.expiryDate = value; }
    public String getStatus() { return status; }
    public void setStatus(String value) { this.status = value; }
    public Vorgang getVorgang() { return vorgang; }
    public void setVorgang(Vorgang value) { this.vorgang = value; }
    public Partner getPartner() { return partner; }
    public void setPartner(Partner value) { this.partner = value; }
    public List<Risiko> getRisiken() { return risiken; }
    public void setRisiken(List<Risiko> value) { this.risiken = value; }
    public Beitrag getBeitrag() { return beitrag; }
    public void setBeitrag(Beitrag value) { this.beitrag = value; }
}
