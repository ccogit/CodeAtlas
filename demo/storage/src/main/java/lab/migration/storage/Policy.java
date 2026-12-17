package lab.migration.storage;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
@Table(name="policy")
public class Policy {
    @Id
    @Column(name = "policy_number")
    private String policyNumber;

    @Column(name = "holder_id")
    private String holderId;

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

    @Column(name = "installment")
    private BigDecimal installment;

    @Column(name = "payments_per_year")
    private int paymentsPerYear;

    @Column(name = "currency")
    private String currency;

    @Column(name = "insured_sum")
    private BigDecimal insuredSum;

    @Column(name = "deductible")
    private BigDecimal deductible;

    @Column(name = "postal_code")
    private String postalCode;

    @Column(name = "country")
    private String country;

    @Column(name = "broker_id")
    private String brokerId;

    @Column(name = "revision")
    private long revision;

    @Column(name = "annual_premium")
    private BigDecimal annualPremium;

    @Column(name = "review_required")
    private boolean reviewRequired;

    public String getPolicyNumber() { return policyNumber; }
    public void setPolicyNumber(String value) { this.policyNumber = value; }
    public String getHolderId() { return holderId; }
    public void setHolderId(String value) { this.holderId = value; }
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
    public BigDecimal getInstallment() { return installment; }
    public void setInstallment(BigDecimal value) { this.installment = value; }
    public int getPaymentsPerYear() { return paymentsPerYear; }
    public void setPaymentsPerYear(int value) { this.paymentsPerYear = value; }
    public String getCurrency() { return currency; }
    public void setCurrency(String value) { this.currency = value; }
    public BigDecimal getInsuredSum() { return insuredSum; }
    public void setInsuredSum(BigDecimal value) { this.insuredSum = value; }
    public BigDecimal getDeductible() { return deductible; }
    public void setDeductible(BigDecimal value) { this.deductible = value; }
    public String getPostalCode() { return postalCode; }
    public void setPostalCode(String value) { this.postalCode = value; }
    public String getCountry() { return country; }
    public void setCountry(String value) { this.country = value; }
    public String getBrokerId() { return brokerId; }
    public void setBrokerId(String value) { this.brokerId = value; }
    public long getRevision() { return revision; }
    public void setRevision(long value) { this.revision = value; }
    public BigDecimal getAnnualPremium() { return annualPremium; }
    public void setAnnualPremium(BigDecimal value) { this.annualPremium = value; }
    public boolean getReviewRequired() { return reviewRequired; }
    public void setReviewRequired(boolean value) { this.reviewRequired = value; }
}
