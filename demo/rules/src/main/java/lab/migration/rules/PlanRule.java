package lab.migration.rules;

import java.util.Locale;

/** Produkt und normalisierter Tarif gemeinsam als Schlüssel. */
public final class PlanRule {
    private PlanRule() {}
    public static String apply(String product, String raw) {
        return product + "-" + raw.trim().toUpperCase(Locale.ROOT);
    }
}
