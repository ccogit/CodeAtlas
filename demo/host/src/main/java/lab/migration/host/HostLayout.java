package lab.migration.host;


public final class HostLayout {
    /** Spaltenname = fachliches Objekt + Host-Feld. */
    public static final String HEADER =
            "VERTRAG.VTR_NR;VERTRAG.SPARTE;VERTRAG.TARIF;VERTRAG.BEGINN;VERTRAG.ABLAUF;VERTRAG.STATUS;" +
            "VORGANG.AEND_NR;" +
            "PARTNER.KD_NR;PARTNER.VERMIT;" +
            "RISIKO.PLZ;RISIKO.LAND;" +
            "BEITRAG.BEITR_CT;BEITRAG.ZAHL_W;BEITRAG.WAEHR;" +
            "DECKUNG.VSUM_CT;" +
            "SELBSTBETEILIGUNG.SELB_CT";
    public static final int WIDTH = 16;
    private HostLayout() {}
}
