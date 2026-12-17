package lab.migration.rules;


/** Fünf Ziffern als Text inklusive führender Null. */
public final class PostalCodeRule {
    private PostalCodeRule() {}
    public static String apply(String raw) {
        return raw.trim();
    }
}
