package lab.migration.rules;

import java.util.Locale;

/** Leerzeichen und Bindestriche entfernen, Großschreibung. Führende Nullen erhalten. */
public final class PolicyNumberRule {
    private PolicyNumberRule() {}
    public static String apply(String raw) {
        return raw.trim().replace("-", "").toUpperCase(Locale.ROOT);
    }
}
