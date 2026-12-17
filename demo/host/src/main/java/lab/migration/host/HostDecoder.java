package lab.migration.host;

import lab.migration.domain.*;

public class HostDecoder {
    public HostPolicy decode(String line) {
        String[] parts = line.split(";", -1);
        if (parts.length != HostLayout.WIDTH) throw new BadRecord("COLUMN_COUNT");
        return new HostPolicy(
                parts[0] /* VTR_NR */,
                parts[1] /* KD_NR */,
                parts[2] /* SPARTE */,
                parts[3] /* TARIF */,
                parts[4] /* BEGINN */,
                parts[5] /* ABLAUF */,
                parts[6] /* STATUS */,
                parts[7] /* BEITR_CT */,
                parts[8] /* ZAHL_W */,
                parts[9] /* WAEHR */,
                parts[10] /* VSUM_CT */,
                parts[11] /* SELB_CT */,
                parts[12] /* PLZ */,
                parts[13] /* LAND */,
                parts[14] /* VERMIT */,
                parts[15] /* AEND_NR */);
    }
}
