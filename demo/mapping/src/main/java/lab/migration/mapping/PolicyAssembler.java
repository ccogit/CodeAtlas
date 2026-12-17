package lab.migration.mapping;

import lab.migration.domain.*;
import lab.migration.rules.*;
import lab.migration.storage.*;
import org.springframework.stereotype.Component;

@Component
public class PolicyAssembler {
    private final InputChecks input = new InputChecks();
    private final DateWindow dates = new DateWindow();
    private final TargetChecks target = new TargetChecks();

    public Vertrag map(HostPolicy row) {
        input.validate(row);
        Vertrag vertrag = vertrag(row.vertrag());
        vertrag.setPartner(partner(row.partner()));
        for (HostRisiko risiko : row.risiken()) vertrag.getRisiken().add(risiko(risiko));
        vertrag.setBeitrag(beitrag(row.beitrag()));
        vertrag.setVorgang(vorgang(row.vorgang(), vertrag.getStatus(), vertrag.getBeitrag()));
        dates.validate(vertrag.getEffectiveDate(), vertrag.getExpiryDate());
        target.validate(vertrag);
        return vertrag;
    }

    private Vertrag vertrag(HostVertrag host) {
        Vertrag vertrag = new Vertrag();
        vertrag.setPolicyNumber(PolicyNumberRule.apply(host.contractNo()));
        vertrag.setProduct(ProductRule.apply(host.lineCode()));
        vertrag.setPlan(PlanRule.apply(vertrag.getProduct(), host.tariffCode()));
        vertrag.setEffectiveDate(EffectiveDateRule.apply(host.startYmd()));
        vertrag.setExpiryDate(ExpiryDateRule.apply(host.endYmd()));
        vertrag.setStatus(StatusRule.apply(host.stateCode()));
        return vertrag;
    }

    private Partner partner(HostPartner host) {
        Partner partner = new Partner();
        partner.setHolderId(HolderIdRule.apply(host.customerNo()));
        partner.setBrokerId(BrokerIdRule.apply(host.agentNo()));
        return partner;
    }

    private Risiko risiko(HostRisiko host) {
        Risiko risiko = new Risiko();
        risiko.setRiskNumber(RiskNumberRule.apply(host.riskNo()));
        risiko.setPostalCode(PostalCodeRule.apply(host.postal()));
        risiko.setCountry(CountryRule.apply(host.countryCode()));
        for (HostDeckung deckung : host.deckungen()) risiko.getDeckungen().add(deckung(deckung));
        return risiko;
    }

    private Deckung deckung(HostDeckung host) {
        Deckung deckung = new Deckung();
        deckung.setCoverageType(CoverageTypeRule.apply(host.coverageCode()));
        deckung.setInsuredSum(InsuredSumRule.apply(host.sumCents()));
        deckung.setSelbstbeteiligung(selbstbeteiligung(host.selbstbeteiligung()));
        return deckung;
    }

    private Selbstbeteiligung selbstbeteiligung(HostSelbstbeteiligung host) {
        Selbstbeteiligung selbstbeteiligung = new Selbstbeteiligung();
        selbstbeteiligung.setDeductible(DeductibleRule.apply(host.excessCents()));
        return selbstbeteiligung;
    }

    private Beitrag beitrag(HostBeitrag host) {
        Beitrag beitrag = new Beitrag();
        beitrag.setInstallment(InstallmentRule.apply(host.premiumCents()));
        beitrag.setPaymentsPerYear(PaymentsPerYearRule.apply(host.frequencyCode()));
        beitrag.setCurrency(CurrencyRule.apply(host.currencyCode()));
        beitrag.setAnnualPremium(AnnualPremiumRule.apply(beitrag.getInstallment(), beitrag.getPaymentsPerYear()));
        return beitrag;
    }

    /** Das Prüfkennzeichen entsteht aus Vertragsstatus und Jahresbeitrag, gehört aber zum Vorgang. */
    private Vorgang vorgang(HostVorgang host, String status, Beitrag beitrag) {
        Vorgang vorgang = new Vorgang();
        vorgang.setRevision(RevisionRule.apply(host.revisionNo()));
        vorgang.setReviewRequired(ReviewRequiredRule.apply(status, beitrag.getAnnualPremium()));
        return vorgang;
    }
}
