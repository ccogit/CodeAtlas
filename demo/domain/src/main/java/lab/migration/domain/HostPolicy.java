package lab.migration.domain;

/** Ein Host-Satz je Vertrag, gegliedert in fachliche Segmente. */
public record HostPolicy(HostVertrag vertrag,
        HostVorgang vorgang,
        HostPartner partner,
        HostRisiko risiko,
        HostBeitrag beitrag,
        HostDeckung deckung,
        HostSelbstbeteiligung selbstbeteiligung) {}
