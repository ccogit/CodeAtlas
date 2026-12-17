package lab.migration.mapping;

import lab.migration.domain.*;
import lab.migration.storage.*;
import java.util.*;

/** Erwartet das frisch zugeordnete Ziel: Risiken und Deckungen stehen dort in der Reihenfolge des Hosts. */
public class TraceSnapshot {
    public PolicyTrace inspect(HostPolicy row, Vertrag vertrag) {
        var fields = new ArrayList<FieldEvidence>();
        String contract = vertrag.getPolicyNumber();
        fields.add(new FieldEvidence(contract, "vertrag.policy_number", "VERTRAG.VTR_NR", "PolicyNumberRule",
                row.vertrag().contractNo(),
                String.valueOf(vertrag.getPolicyNumber())));
        fields.add(new FieldEvidence(contract, "vertrag.product", "VERTRAG.SPARTE", "ProductRule",
                row.vertrag().lineCode(),
                String.valueOf(vertrag.getProduct())));
        fields.add(new FieldEvidence(contract, "vertrag.plan", "VERTRAG.SPARTE + VERTRAG.TARIF", "PlanRule",
                row.vertrag().lineCode() + " | " + row.vertrag().tariffCode(),
                String.valueOf(vertrag.getPlan())));
        fields.add(new FieldEvidence(contract, "vertrag.effective_date", "VERTRAG.BEGINN", "EffectiveDateRule",
                row.vertrag().startYmd(),
                String.valueOf(vertrag.getEffectiveDate())));
        fields.add(new FieldEvidence(contract, "vertrag.expiry_date", "VERTRAG.ABLAUF", "ExpiryDateRule",
                row.vertrag().endYmd(),
                String.valueOf(vertrag.getExpiryDate())));
        fields.add(new FieldEvidence(contract, "vertrag.status", "VERTRAG.STATUS", "StatusRule",
                row.vertrag().stateCode(),
                String.valueOf(vertrag.getStatus())));
        fields.add(new FieldEvidence(contract, "vorgang.revision", "VORGANG.AEND_NR", "RevisionRule",
                row.vorgang().revisionNo(),
                String.valueOf(vertrag.getVorgang().getRevision())));
        fields.add(new FieldEvidence(contract, "vorgang.review_required", "VERTRAG.STATUS + BEITRAG.BEITR_CT + BEITRAG.ZAHL_W", "ReviewRequiredRule",
                row.vertrag().stateCode() + " | " + row.beitrag().premiumCents() + " | " + row.beitrag().frequencyCode(),
                String.valueOf(vertrag.getVorgang().getReviewRequired())));
        fields.add(new FieldEvidence(contract, "partner.holder_id", "PARTNER.KD_NR", "HolderIdRule",
                row.partner().customerNo(),
                String.valueOf(vertrag.getPartner().getHolderId())));
        fields.add(new FieldEvidence(contract, "partner.broker_id", "PARTNER.VERMIT", "BrokerIdRule",
                row.partner().agentNo(),
                String.valueOf(vertrag.getPartner().getBrokerId())));
        fields.add(new FieldEvidence(contract, "beitrag.installment", "BEITRAG.BEITR_CT", "InstallmentRule",
                row.beitrag().premiumCents(),
                String.valueOf(vertrag.getBeitrag().getInstallment())));
        fields.add(new FieldEvidence(contract, "beitrag.payments_per_year", "BEITRAG.ZAHL_W", "PaymentsPerYearRule",
                row.beitrag().frequencyCode(),
                String.valueOf(vertrag.getBeitrag().getPaymentsPerYear())));
        fields.add(new FieldEvidence(contract, "beitrag.currency", "BEITRAG.WAEHR", "CurrencyRule",
                row.beitrag().currencyCode(),
                String.valueOf(vertrag.getBeitrag().getCurrency())));
        fields.add(new FieldEvidence(contract, "beitrag.annual_premium", "BEITRAG.BEITR_CT + BEITRAG.ZAHL_W", "AnnualPremiumRule",
                row.beitrag().premiumCents() + " | " + row.beitrag().frequencyCode(),
                String.valueOf(vertrag.getBeitrag().getAnnualPremium())));
        for (int i = 0; i < row.risiken().size(); i++) {
            HostRisiko hostRisiko = row.risiken().get(i);
            Risiko risiko = vertrag.getRisiken().get(i);
            String riskId = contract + "/" + risiko.getRiskNumber();
            fields.add(new FieldEvidence(riskId, "risiko.risk_number", "RISIKO.RIS_NR", "RiskNumberRule",
                    hostRisiko.riskNo(),
                    String.valueOf(risiko.getRiskNumber())));
            fields.add(new FieldEvidence(riskId, "risiko.postal_code", "RISIKO.PLZ", "PostalCodeRule",
                    hostRisiko.postal(),
                    String.valueOf(risiko.getPostalCode())));
            fields.add(new FieldEvidence(riskId, "risiko.country", "RISIKO.LAND", "CountryRule",
                    hostRisiko.countryCode(),
                    String.valueOf(risiko.getCountry())));
            for (int k = 0; k < hostRisiko.deckungen().size(); k++) {
                HostDeckung hostDeckung = hostRisiko.deckungen().get(k);
                Deckung deckung = risiko.getDeckungen().get(k);
                String coverId = riskId + "/" + deckung.getCoverageType();
                fields.add(new FieldEvidence(coverId, "deckung.coverage_type", "DECKUNG.DECK_ART", "CoverageTypeRule",
                        hostDeckung.coverageCode(),
                        String.valueOf(deckung.getCoverageType())));
                fields.add(new FieldEvidence(coverId, "deckung.insured_sum", "DECKUNG.VSUM_CT", "InsuredSumRule",
                        hostDeckung.sumCents(),
                        String.valueOf(deckung.getInsuredSum())));
                fields.add(new FieldEvidence(coverId, "selbstbeteiligung.deductible", "SELBSTBETEILIGUNG.SELB_CT", "DeductibleRule",
                        hostDeckung.selbstbeteiligung().excessCents(),
                        String.valueOf(deckung.getSelbstbeteiligung().getDeductible())));
            }
        }
        return new PolicyTrace(contract, List.copyOf(fields));
    }
}
