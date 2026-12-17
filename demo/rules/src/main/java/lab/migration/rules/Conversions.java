package lab.migration.rules;

import java.math.BigDecimal;
import java.time.*;
import java.time.format.DateTimeFormatter;
import lab.migration.domain.BadRecord;

final class Conversions {
    private Conversions() {}
    static String digits(String raw) {
        if (raw == null || !raw.matches("[0-9]{1,14}")) throw new BadRecord("INVALID_NUMBER");
        return raw;
    }
    static BigDecimal cents(String raw) {
        return new BigDecimal(digits(raw)).movePointLeft(2);
    }
    static LocalDate date(String raw) {
        try {
            return LocalDate.parse(raw, DateTimeFormatter.BASIC_ISO_DATE);
        } catch (DateTimeException ex) {
            throw new BadRecord("INVALID_DATE");
        }
    }
}
