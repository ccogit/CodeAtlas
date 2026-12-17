package lab.migration.host;

import java.util.*;

/** Synthetic identifiers and deterministic values, no customer data. */
public class SamplePortfolio {
    /** Ein bis drei Risiken mit je ein bis zwei Deckungen. */
    public List<String> records(long index) {
        String frequency = switch ((int) (index % 4)) {
            case 0 -> "M";
            case 1 -> "V";
            case 2 -> "H";
            default -> "J";
        };
        var lines = new ArrayList<String>();
        lines.add("VERTRAG;S-" + index + ";01;F1;20240101;99991231;A");
        lines.add("VORGANG;0001");
        lines.add("PARTNER;K" + index + ";000000");
        lines.add("BEITRAG;" + (1000 + index % 30000) + ";" + frequency + ";EUR");
        for (int risk = 1; risk <= 1 + index % 3; risk++) {
            lines.add("RISIKO;00" + risk + ";01234;D");
            lines.add("DECKUNG;HP;3000000");
            lines.add("SELBSTBETEILIGUNG;15000");
            if (index % 2 == 0) {
                lines.add("DECKUNG;TK;2000000");
                lines.add("SELBSTBETEILIGUNG;");
            }
        }
        return lines;
    }
}
