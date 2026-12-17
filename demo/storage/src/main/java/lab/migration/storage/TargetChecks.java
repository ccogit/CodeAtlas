package lab.migration.storage;

import lab.migration.domain.BadRecord;

public class TargetChecks {
    public void validate(Policy policy) {
        if (policy.getDeductible().compareTo(policy.getInsuredSum()) > 0) throw new BadRecord("EXCESS_OVER_SUM");
    }
}
