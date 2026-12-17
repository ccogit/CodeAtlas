# CA-4: Mehrere Risiken und Deckungen pro Vertrag

- Host-Datei mit einer Zeile je Satzart. `HostContractReader` bildet je Vertrag ein Item. Beleg: `HostDecoderTest` inklusive Restart an der Vertragsgrenze.
- Ziel: Vertrag 1:n Risiko 1:n Deckung, je Deckung eine Selbstbeteiligung. Neue Attribute `Risiko.riskNumber` und `Deckung.coverageType`. Beleg: `MigrationTest`, `TraceTest`.
- Ablehnung bei fehlenden oder doppelten Risiken und Deckungen. Beleg: `RiskStructureTest`.
- Feldvergleich 20 von 20, Restart-Lauf und 10.000 Verträge mit 512 MB Heap erfolgreich.
- Nicht geprüft: `AtlasTest.kt` (benötigt das Testframework von IDEA 2024.3).
