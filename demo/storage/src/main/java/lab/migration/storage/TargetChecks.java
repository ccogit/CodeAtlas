package lab.migration.storage;

import lab.migration.domain.BadRecord;

public class TargetChecks {
    public void validate(Vertrag vertrag) {
        Deckung deckung = vertrag.getRisiko().getDeckung();
        if (deckung.getSelbstbeteiligung().getDeductible().compareTo(deckung.getInsuredSum()) > 0) throw new BadRecord("EXCESS_OVER_SUM");
    }
}
