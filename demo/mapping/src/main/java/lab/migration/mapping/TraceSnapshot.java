package lab.migration.mapping;

import lab.migration.domain.*;
import lab.migration.storage.Policy;
import java.util.List;

public class TraceSnapshot {
    public PolicyTrace inspect(HostPolicy row, Policy policy) {
        return new PolicyTrace(policy.getPolicyNumber(), List.of(
                new FieldEvidence("policy.policy_number", "VTR_NR", "PolicyNumberRule",
                        row.contractNo(), String.valueOf(policy.getPolicyNumber())),
                new FieldEvidence("policy.holder_id", "KD_NR", "HolderIdRule",
                        row.customerNo(), String.valueOf(policy.getHolderId())),
                new FieldEvidence("policy.product", "SPARTE", "ProductRule",
                        row.lineCode(), String.valueOf(policy.getProduct())),
                new FieldEvidence("policy.plan", "SPARTE + TARIF", "PlanRule",
                        row.lineCode() + " | " + row.tariffCode(), String.valueOf(policy.getPlan())),
                new FieldEvidence("policy.effective_date", "BEGINN", "EffectiveDateRule",
                        row.startYmd(), String.valueOf(policy.getEffectiveDate())),
                new FieldEvidence("policy.expiry_date", "ABLAUF", "ExpiryDateRule",
                        row.endYmd(), String.valueOf(policy.getExpiryDate())),
                new FieldEvidence("policy.status", "STATUS", "StatusRule",
                        row.stateCode(), String.valueOf(policy.getStatus())),
                new FieldEvidence("policy.installment", "BEITR_CT", "InstallmentRule",
                        row.premiumCents(), String.valueOf(policy.getInstallment())),
                new FieldEvidence("policy.payments_per_year", "ZAHL_W", "PaymentsPerYearRule",
                        row.frequencyCode(), String.valueOf(policy.getPaymentsPerYear())),
                new FieldEvidence("policy.currency", "WAEHR", "CurrencyRule",
                        row.currencyCode(), String.valueOf(policy.getCurrency())),
                new FieldEvidence("policy.insured_sum", "VSUM_CT", "InsuredSumRule",
                        row.sumCents(), String.valueOf(policy.getInsuredSum())),
                new FieldEvidence("policy.deductible", "SELB_CT", "DeductibleRule",
                        row.excessCents(), String.valueOf(policy.getDeductible())),
                new FieldEvidence("policy.postal_code", "PLZ", "PostalCodeRule",
                        row.postal(), String.valueOf(policy.getPostalCode())),
                new FieldEvidence("policy.country", "LAND", "CountryRule",
                        row.countryCode(), String.valueOf(policy.getCountry())),
                new FieldEvidence("policy.broker_id", "VERMIT", "BrokerIdRule",
                        row.agentNo(), String.valueOf(policy.getBrokerId())),
                new FieldEvidence("policy.revision", "AEND_NR", "RevisionRule",
                        row.revisionNo(), String.valueOf(policy.getRevision())),
                new FieldEvidence("policy.annual_premium", "BEITR_CT + ZAHL_W", "AnnualPremiumRule",
                        row.premiumCents() + " | " + row.frequencyCode(), String.valueOf(policy.getAnnualPremium())),
                new FieldEvidence("policy.review_required", "STATUS + BEITR_CT + ZAHL_W", "ReviewRequiredRule",
                        row.stateCode() + " | " + row.premiumCents() + " | " + row.frequencyCode(), String.valueOf(policy.getReviewRequired()))));
    }
}
