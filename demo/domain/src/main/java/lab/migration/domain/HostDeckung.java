package lab.migration.domain;

/** Segment DECKUNG: Deckungsart und Versicherungssumme mit der zugehörigen Selbstbeteiligung. */
public record HostDeckung(String coverageCode,
        String sumCents,
        HostSelbstbeteiligung selbstbeteiligung) {}
