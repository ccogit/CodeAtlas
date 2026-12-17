package lab.migration.storage;

import jakarta.persistence.*;

@Entity
@Table(name="migration_reject")
public class Reject {
    @Id
    @Column(name = "source_line")
    private String sourceLine;

    @Column(name = "reason")
    private String reason;

    @Column(name = "policy_number")
    private String policyNumber;

    public String getSourceLine() { return sourceLine; }
    public void setSourceLine(String value) { this.sourceLine = value; }
    public String getReason() { return reason; }
    public void setReason(String value) { this.reason = value; }
    public String getPolicyNumber() { return policyNumber; }
    public void setPolicyNumber(String value) { this.policyNumber = value; }
}
