package lab.migration.rules;


/** 000000 oder leer → null, sonst AG- voranstellen. */
public final class BrokerIdRule {
    private BrokerIdRule() {}
    public static String apply(String raw) {
        return raw.isBlank() || raw.equals("000000") ? null : "AG-" + raw;
    }
}
