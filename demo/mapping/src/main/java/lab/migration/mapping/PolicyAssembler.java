package lab.migration.mapping;

import lab.migration.domain.HostPolicy;
import lab.migration.rules.*;
import lab.migration.storage.*;
import org.springframework.stereotype.Component;

@Component
public class PolicyAssembler {
    private final InputChecks input = new InputChecks();
    private final DateWindow dates = new DateWindow();
    private final TargetChecks target = new TargetChecks();

    public Policy map(HostPolicy row) {
        input.validate(row);
        Policy policy = new Policy();
        policy.setPolicyNumber(PolicyNumberRule.apply(row.contractNo()));
        policy.setHolderId(HolderIdRule.apply(row.customerNo()));
        policy.setProduct(ProductRule.apply(row.lineCode()));
        policy.setPlan(PlanRule.apply(policy.getProduct(), row.tariffCode()));
        policy.setEffectiveDate(EffectiveDateRule.apply(row.startYmd()));
        policy.setExpiryDate(ExpiryDateRule.apply(row.endYmd()));
        policy.setStatus(StatusRule.apply(row.stateCode()));
        policy.setInstallment(InstallmentRule.apply(row.premiumCents()));
        policy.setPaymentsPerYear(PaymentsPerYearRule.apply(row.frequencyCode()));
        policy.setCurrency(CurrencyRule.apply(row.currencyCode()));
        policy.setInsuredSum(InsuredSumRule.apply(row.sumCents()));
        policy.setDeductible(DeductibleRule.apply(row.excessCents()));
        policy.setPostalCode(PostalCodeRule.apply(row.postal()));
        policy.setCountry(CountryRule.apply(row.countryCode()));
        policy.setBrokerId(BrokerIdRule.apply(row.agentNo()));
        policy.setRevision(RevisionRule.apply(row.revisionNo()));
        policy.setAnnualPremium(AnnualPremiumRule.apply(policy.getInstallment(), policy.getPaymentsPerYear()));
        policy.setReviewRequired(ReviewRequiredRule.apply(policy.getStatus(), policy.getAnnualPremium()));
        dates.validate(policy.getEffectiveDate(), policy.getExpiryDate());
        target.validate(policy);
        return policy;
    }
}
