package lab.migration.mapping;

import lab.migration.domain.*;
import lab.migration.storage.*;
import java.util.List;

public class TraceSnapshot {
    public PolicyTrace inspect(HostPolicy row, Vertrag vertrag) {
        Vorgang vorgang = vertrag.getVorgang();
        Partner partner = vertrag.getPartner();
        Risiko risiko = vertrag.getRisiko();
        Beitrag beitrag = vertrag.getBeitrag();
        Deckung deckung = risiko.getDeckung();
        return new PolicyTrace(vertrag.getPolicyNumber(), List.of(
                new FieldEvidence("vertrag.policy_number", "VERTRAG.VTR_NR", "PolicyNumberRule",
                        row.vertrag().contractNo(),
                        String.valueOf(vertrag.getPolicyNumber())),
                new FieldEvidence("vertrag.product", "VERTRAG.SPARTE", "ProductRule",
                        row.vertrag().lineCode(),
                        String.valueOf(vertrag.getProduct())),
                new FieldEvidence("vertrag.plan", "VERTRAG.SPARTE + VERTRAG.TARIF", "PlanRule",
                        row.vertrag().lineCode() + " | " + row.vertrag().tariffCode(),
                        String.valueOf(vertrag.getPlan())),
                new FieldEvidence("vertrag.effective_date", "VERTRAG.BEGINN", "EffectiveDateRule",
                        row.vertrag().startYmd(),
                        String.valueOf(vertrag.getEffectiveDate())),
                new FieldEvidence("vertrag.expiry_date", "VERTRAG.ABLAUF", "ExpiryDateRule",
                        row.vertrag().endYmd(),
                        String.valueOf(vertrag.getExpiryDate())),
                new FieldEvidence("vertrag.status", "VERTRAG.STATUS", "StatusRule",
                        row.vertrag().stateCode(),
                        String.valueOf(vertrag.getStatus())),
                new FieldEvidence("vorgang.revision", "VORGANG.AEND_NR", "RevisionRule",
                        row.vorgang().revisionNo(),
                        String.valueOf(vorgang.getRevision())),
                new FieldEvidence("vorgang.review_required", "VERTRAG.STATUS + BEITRAG.BEITR_CT + BEITRAG.ZAHL_W", "ReviewRequiredRule",
                        row.vertrag().stateCode() + " | " + row.beitrag().premiumCents() + " | " + row.beitrag().frequencyCode(),
                        String.valueOf(vorgang.getReviewRequired())),
                new FieldEvidence("partner.holder_id", "PARTNER.KD_NR", "HolderIdRule",
                        row.partner().customerNo(),
                        String.valueOf(partner.getHolderId())),
                new FieldEvidence("partner.broker_id", "PARTNER.VERMIT", "BrokerIdRule",
                        row.partner().agentNo(),
                        String.valueOf(partner.getBrokerId())),
                new FieldEvidence("risiko.postal_code", "RISIKO.PLZ", "PostalCodeRule",
                        row.risiko().postal(),
                        String.valueOf(risiko.getPostalCode())),
                new FieldEvidence("risiko.country", "RISIKO.LAND", "CountryRule",
                        row.risiko().countryCode(),
                        String.valueOf(risiko.getCountry())),
                new FieldEvidence("beitrag.installment", "BEITRAG.BEITR_CT", "InstallmentRule",
                        row.beitrag().premiumCents(),
                        String.valueOf(beitrag.getInstallment())),
                new FieldEvidence("beitrag.payments_per_year", "BEITRAG.ZAHL_W", "PaymentsPerYearRule",
                        row.beitrag().frequencyCode(),
                        String.valueOf(beitrag.getPaymentsPerYear())),
                new FieldEvidence("beitrag.currency", "BEITRAG.WAEHR", "CurrencyRule",
                        row.beitrag().currencyCode(),
                        String.valueOf(beitrag.getCurrency())),
                new FieldEvidence("beitrag.annual_premium", "BEITRAG.BEITR_CT + BEITRAG.ZAHL_W", "AnnualPremiumRule",
                        row.beitrag().premiumCents() + " | " + row.beitrag().frequencyCode(),
                        String.valueOf(beitrag.getAnnualPremium())),
                new FieldEvidence("deckung.insured_sum", "DECKUNG.VSUM_CT", "InsuredSumRule",
                        row.deckung().sumCents(),
                        String.valueOf(deckung.getInsuredSum())),
                new FieldEvidence("selbstbeteiligung.deductible", "SELBSTBETEILIGUNG.SELB_CT", "DeductibleRule",
                        row.selbstbeteiligung().excessCents(),
                        String.valueOf(deckung.getSelbstbeteiligung().getDeductible()))));
    }
}
