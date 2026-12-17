package lab.migration.rules;

import lab.migration.domain.*;

public final class InputChecks {
    public void validate(HostPolicy row) {
        if (row.vertrag().contractNo() == null || !row.vertrag().contractNo().trim().matches("[A-Za-z0-9]+(-[A-Za-z0-9]+)*"))
            throw new BadRecord("INVALID_KEY");
        if (row.partner().customerNo().isBlank()) throw new BadRecord("MISSING_HOLDER");
        if (row.vertrag().tariffCode().isBlank()) throw new BadRecord("MISSING_PLAN");
        if (row.risiken().isEmpty()) throw new BadRecord("MISSING_RISK");
        for (HostRisiko risiko : row.risiken()) {
            if (!risiko.postal().trim().matches("[0-9]{5}")) throw new BadRecord("INVALID_POSTAL");
            if (risiko.deckungen().isEmpty()) throw new BadRecord("MISSING_COVERAGE");
        }
    }
}
