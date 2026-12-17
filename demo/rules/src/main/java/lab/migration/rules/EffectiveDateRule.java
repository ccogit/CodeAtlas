package lab.migration.rules;

import java.time.LocalDate;

/** Striktes Datum YYYYMMDD. */
public final class EffectiveDateRule {
    private EffectiveDateRule() {}
    public static LocalDate apply(String raw) {
        return Conversions.date(raw);
    }
}
