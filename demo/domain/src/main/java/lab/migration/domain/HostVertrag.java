package lab.migration.domain;

/** Segment VERTRAG: Schlüssel, Sparte, Tarif, Laufzeit und Status. */
public record HostVertrag(String contractNo,
        String lineCode,
        String tariffCode,
        String startYmd,
        String endYmd,
        String stateCode) {}
