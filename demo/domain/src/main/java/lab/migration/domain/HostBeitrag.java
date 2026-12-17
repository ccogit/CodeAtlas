package lab.migration.domain;

/** Segment BEITRAG: Ratenbetrag, Zahlweise und Währung. */
public record HostBeitrag(String premiumCents,
        String frequencyCode,
        String currencyCode) {}
