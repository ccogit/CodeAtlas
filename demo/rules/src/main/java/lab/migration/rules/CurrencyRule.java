package lab.migration.rules;

import java.util.Locale;

/** Leer → EUR, sonst Großschreibung. Keine Umrechnung. */
public final class CurrencyRule {
    private CurrencyRule() {}
    public static String apply(String raw) {
        return raw.isBlank() ? "EUR" : raw.trim().toUpperCase(Locale.ROOT);
    }
}
