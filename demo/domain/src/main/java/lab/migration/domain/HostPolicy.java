package lab.migration.domain;

import java.util.List;

/** Ein Host-Vertrag, zusammengesetzt aus seinen Satzarten. Er enthält beliebig viele Risiken. */
public record HostPolicy(HostVertrag vertrag,
        HostVorgang vorgang,
        HostPartner partner,
        HostBeitrag beitrag,
        List<HostRisiko> risiken) {}
