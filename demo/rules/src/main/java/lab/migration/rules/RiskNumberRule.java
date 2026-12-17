package lab.migration.rules;


/** Laufende Nummer im Vertrag ohne führende Nullen. */
public final class RiskNumberRule {
    private RiskNumberRule() {}
    public static long apply(String raw) {
        return Long.parseLong(Conversions.digits(raw));
    }
}
