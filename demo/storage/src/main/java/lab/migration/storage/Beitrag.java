package lab.migration.storage;

import jakarta.persistence.*;
import java.math.BigDecimal;

/** Rate, Zahlweise und daraus abgeleiteter Jahresbeitrag. */
@Entity
@Table(name="beitrag")
public class Beitrag {
    /** Technischer Schlüssel, kein migriertes Attribut. */
    @Id
    @GeneratedValue
    private Long id;

    @Column(name = "installment")
    private BigDecimal installment;

    @Column(name = "payments_per_year")
    private int paymentsPerYear;

    @Column(name = "currency")
    private String currency;

    @Column(name = "annual_premium")
    private BigDecimal annualPremium;

    public BigDecimal getInstallment() { return installment; }
    public void setInstallment(BigDecimal value) { this.installment = value; }
    public int getPaymentsPerYear() { return paymentsPerYear; }
    public void setPaymentsPerYear(int value) { this.paymentsPerYear = value; }
    public String getCurrency() { return currency; }
    public void setCurrency(String value) { this.currency = value; }
    public BigDecimal getAnnualPremium() { return annualPremium; }
    public void setAnnualPremium(BigDecimal value) { this.annualPremium = value; }
}
