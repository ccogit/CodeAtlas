package lab.migration.rules;


/** Randzeichen entfernen und PH- voranstellen. */
public final class HolderIdRule {
    private HolderIdRule() {}
    public static String apply(String raw) {
        return "PH-" + raw.trim();
    }
}
