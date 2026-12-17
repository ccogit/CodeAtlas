# CA-2: Migrationsdemo in fachliche Objekte gliedern

- Host: `HostPolicy` besteht aus sieben Segmenten, die CSV-Kopfzeile nennt je Spalte `OBJEKT.FELD`. Beleg: `HostDecoderTest`.
- Ziel: `Vertrag` mit Vorgang, Partner, Beitrag, Risiko → Deckung → Selbstbeteiligung, je Objekt eine Tabelle. Beleg: `MigrationTest`, `TraceTest`.
- Feldvergleich inklusive Objekt: 18 von 18. Beleg: `python demo/check_lineage.py`.
- Belege in `demo/evidence/` über die REST-Endpunkte neu erhoben. Die Werte je Attribut sind unverändert.
- Mengenlauf mit 10.000 Verträgen und 512 MB Heap erfolgreich.

## Nicht geprüft

`intellij/src/test/kotlin/AtlasTest.kt` ist an die neuen Objekte angepasst, lief aber nicht. Der Plugin-Build setzt
IDEA 2024.3 voraus. Lokal ist nur 2026.3 installiert, dort fehlen die benötigten JCEF- und Testklassen.

## Beobachtung

`gradle testPlugin` scheitert unter Windows schon beim Start von `java.exe`, vermutlich wegen der Länge des Klassenpfads.
