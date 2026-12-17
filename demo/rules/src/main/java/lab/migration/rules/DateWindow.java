package lab.migration.rules;

import lab.migration.domain.BadRecord;
import java.time.LocalDate;

public class DateWindow {
    public void validate(LocalDate start, LocalDate end) {
        if (end != null && end.isBefore(start)) throw new BadRecord("END_BEFORE_START");
    }
}
