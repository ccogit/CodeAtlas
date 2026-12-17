package lab.migration.host;

import lab.migration.domain.*;

public class HostDecoder {
    public HostPolicy decode(String line) {
        String[] parts = line.split(";", -1);
        if (parts.length != HostLayout.WIDTH) throw new BadRecord("COLUMN_COUNT");
        return new HostPolicy(
                new HostVertrag(
                        parts[0] /* VERTRAG.VTR_NR */,
                        parts[1] /* VERTRAG.SPARTE */,
                        parts[2] /* VERTRAG.TARIF */,
                        parts[3] /* VERTRAG.BEGINN */,
                        parts[4] /* VERTRAG.ABLAUF */,
                        parts[5] /* VERTRAG.STATUS */),
                new HostVorgang(
                        parts[6] /* VORGANG.AEND_NR */),
                new HostPartner(
                        parts[7] /* PARTNER.KD_NR */,
                        parts[8] /* PARTNER.VERMIT */),
                new HostRisiko(
                        parts[9] /* RISIKO.PLZ */,
                        parts[10] /* RISIKO.LAND */),
                new HostBeitrag(
                        parts[11] /* BEITRAG.BEITR_CT */,
                        parts[12] /* BEITRAG.ZAHL_W */,
                        parts[13] /* BEITRAG.WAEHR */),
                new HostDeckung(
                        parts[14] /* DECKUNG.VSUM_CT */),
                new HostSelbstbeteiligung(
                        parts[15] /* SELBSTBETEILIGUNG.SELB_CT */));
    }
}
