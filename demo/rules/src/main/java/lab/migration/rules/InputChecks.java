package lab.migration.rules;

import lab.migration.domain.*;

public final class InputChecks {
    public void validate(HostPolicy row) {
        if (row.contractNo() == null || !row.contractNo().trim().matches("[A-Za-z0-9]+(-[A-Za-z0-9]+)*"))
            throw new BadRecord("INVALID_KEY");
        if (row.customerNo().isBlank()) throw new BadRecord("MISSING_HOLDER");
        if (!row.postal().trim().matches("[0-9]{5}")) throw new BadRecord("INVALID_POSTAL");
        if (row.tariffCode().isBlank()) throw new BadRecord("MISSING_PLAN");
    }
}
