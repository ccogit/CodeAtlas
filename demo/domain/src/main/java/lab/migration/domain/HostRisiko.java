package lab.migration.domain;

import java.util.List;

/** Segment RISIKO: Nummer und Ort eines versicherten Risikos mit seinen Deckungen. */
public record HostRisiko(String riskNo,
        String postal,
        String countryCode,
        List<HostDeckung> deckungen) {}
