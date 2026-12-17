package lab.migration.host;

import java.util.List;

/**
 * Satzarten der Host-Datei. Die Kopfzeilen nennen je Satzart alle Spalten als OBJEKT.FELD.
 * Ein Vertrag beginnt mit VERTRAG. Danach folgen VORGANG, PARTNER, BEITRAG und je Risiko ein RISIKO
 * mit beliebig vielen Paaren aus DECKUNG und SELBSTBETEILIGUNG.
 */
public final class HostLayout {
    public static final String START = "VERTRAG";
    public static final List<String> HEADER = List.of(
            "SATZART;VERTRAG.VTR_NR;VERTRAG.SPARTE;VERTRAG.TARIF;VERTRAG.BEGINN;VERTRAG.ABLAUF;VERTRAG.STATUS",
            "SATZART;VORGANG.AEND_NR",
            "SATZART;PARTNER.KD_NR;PARTNER.VERMIT",
            "SATZART;BEITRAG.BEITR_CT;BEITRAG.ZAHL_W;BEITRAG.WAEHR",
            "SATZART;RISIKO.RIS_NR;RISIKO.PLZ;RISIKO.LAND",
            "SATZART;DECKUNG.DECK_ART;DECKUNG.VSUM_CT",
            "SATZART;SELBSTBETEILIGUNG.SELB_CT");
    private HostLayout() {}

    /** Spalten einer Satzart ohne die führende Spalte SATZART. Leer bei unbekannter Satzart. */
    public static List<String> columns(String type) {
        for (String header : HEADER) {
            if (header.startsWith("SATZART;" + type + ".")) {
                var names = List.of(header.split(";"));
                return names.subList(1, names.size());
            }
        }
        return List.of();
    }
}
