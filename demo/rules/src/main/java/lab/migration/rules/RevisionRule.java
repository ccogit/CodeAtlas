package lab.migration.rules;


/** Dezimale Versionsnummer ohne führende Nullen. */
public final class RevisionRule {
    private RevisionRule() {}
    public static long apply(String raw) {
        return Long.parseLong(Conversions.digits(raw));
    }
}
