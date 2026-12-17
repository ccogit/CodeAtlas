package lab.migration.rules;

import java.time.LocalDate;

/** 99991231 oder 00000000 → null, sonst striktes Datum. */
public final class ExpiryDateRule {
    private ExpiryDateRule() {}
    public static LocalDate apply(String raw) {
        return raw.equals("99991231") || raw.equals("00000000") ? null : Conversions.date(raw);
    }
}
