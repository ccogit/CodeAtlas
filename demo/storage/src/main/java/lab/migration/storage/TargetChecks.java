package lab.migration.storage;

import lab.migration.domain.BadRecord;
import java.util.HashSet;

public class TargetChecks {
    public void validate(Vertrag vertrag) {
        var numbers = new HashSet<Long>();
        for (Risiko risiko : vertrag.getRisiken()) {
            if (!numbers.add(risiko.getRiskNumber())) throw new BadRecord("DUPLICATE_RISK");
            var types = new HashSet<String>();
            for (Deckung deckung : risiko.getDeckungen()) {
                if (!types.add(deckung.getCoverageType())) throw new BadRecord("DUPLICATE_COVERAGE");
                if (deckung.getSelbstbeteiligung().getDeductible().compareTo(deckung.getInsuredSum()) > 0)
                    throw new BadRecord("EXCESS_OVER_SUM");
            }
        }
    }
}
