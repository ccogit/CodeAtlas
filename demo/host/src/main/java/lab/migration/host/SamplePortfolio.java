package lab.migration.host;


/** Synthetic identifiers and deterministic values, no customer data. */
public class SamplePortfolio {
    public String line(long index) {
        String id = "S-" + index;
        String frequency = switch ((int) (index % 4)) {
            case 0 -> "M";
            case 1 -> "V";
            case 2 -> "H";
            default -> "J";
        };
        return String.join(";",
                id, "01", "F1", "20240101", "99991231", "A",        // VERTRAG
                "0001",                                             // VORGANG
                "K" + index, "000000",                              // PARTNER
                "01234", "D",                                       // RISIKO
                Long.toString(1000 + index % 30000), frequency, "EUR", // BEITRAG
                "3000000",                                          // DECKUNG
                "15000");                                           // SELBSTBETEILIGUNG
    }
}
