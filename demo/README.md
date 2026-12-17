# Vertragsmigration mit Spring Batch

Die Demo simuliert den Umstieg von einem Host-Vertragsbestand auf ein relationales Zielmodell. Alle Daten, Tarifcodes und fachlichen Regeln sind erfunden. Der Host liefert hier einen bereits dekodierten UTF-8-Export mit Semikolon als Trenner. EBCDIC, Copybooks und gepackte Dezimalfelder sind keine Bestandteile der Demo.

**Einstieg** · [Interaktiver Feldvergleich zum Herunterladen](https://github.com/ccogit/CodeAtlas/raw/refs/heads/main/demo/reports/Vertragsmigration.html) · [16 Analyseaufgaben mit Soll-Ergebnissen](AUFGABEN.md) · [Feldmatrix](lineage.csv) · [Eingabe](app/src/main/resources/host.csv) · [Zuweisungen](mapping/src/main/java/lab/migration/mapping/PolicyAssembler.java) · [Zielmodell](storage/src/main/java/lab/migration/storage/Vertrag.java)

## Fachliche Objekte

Jedes Attribut gehört auf beiden Seiten zu einem fachlichen Objekt. Die Kopfzeile der Host-Datei nennt es vor dem Feldnamen, zum Beispiel `BEITRAG.BEITR_CT`.

| Host-Segment | Host-Felder | Zielobjekt = Tabelle | Zielattribute |
| --- | --- | --- | --- |
| HostVertrag | VTR_NR, SPARTE, TARIF, BEGINN, ABLAUF, STATUS | Vertrag | policyNumber, product, plan, effectiveDate, expiryDate, status |
| HostVorgang | AEND_NR | Vorgang | revision, reviewRequired |
| HostPartner | KD_NR, VERMIT | Partner | holderId, brokerId |
| HostBeitrag | BEITR_CT, ZAHL_W, WAEHR | Beitrag | installment, paymentsPerYear, currency, annualPremium |
| HostRisiko (1–n) | RIS_NR, PLZ, LAND | Risiko | riskNumber, postalCode, country |
| HostDeckung (1–n je Risiko) | DECK_ART, VSUM_CT | Deckung | coverageType, insuredSum |
| HostSelbstbeteiligung (1 je Deckung) | SELB_CT | Selbstbeteiligung | deductible |

Host und Ziel bilden dieselbe Hierarchie.

```text
Vertrag
├── Vorgang
├── Partner
├── Beitrag
└── Risiko 1–n
    └── Deckung 1–n
        └── Selbstbeteiligung
```

Die Host-Datei enthält eine Zeile je Satzart. Die sieben Kopfzeilen beschreiben die Spalten. Ein Vertrag beginnt mit `VERTRAG` und reicht bis zum nächsten. Eine Deckung gehört zum zuletzt genannten Risiko, eine Selbstbeteiligung zur zuletzt genannten Deckung. Der [HostContractReader](host/src/main/java/lab/migration/host/HostContractReader.java) fasst die Sätze zu einem Item zusammen.

```text
VERTRAG; 00-4711 ;01; k1 ;20200101;99991231;A
VORGANG;0003
PARTNER;00008;000007
BEITRAG;000012345;M;eur
RISIKO;001;01234;D
DECKUNG;HP;5000000
SELBSTBETEILIGUNG;15000
DECKUNG;VK;2500000
SELBSTBETEILIGUNG;50000
RISIKO;002;20095;D
DECKUNG;HP;5000000
SELBSTBETEILIGUNG;15000
```

Fachlich abgelehnt werden Verträge ohne Risiko (`MISSING_RISK`), Risiken ohne Deckung (`MISSING_COVERAGE`), doppelte Risikonummern (`DUPLICATE_RISK`) und doppelte Deckungsarten je Risiko (`DUPLICATE_COVERAGE`). Der Beitrag gilt für den gesamten Vertrag und wird nicht auf Risiken verteilt.

Ein Zielattribut entsteht nicht immer aus dem gleichnamigen Segment. `Vorgang.reviewRequired` hängt von `HostVertrag.stateCode` sowie `HostBeitrag.premiumCents` und `HostBeitrag.frequencyCode` ab.

## In IntelliJ ausprobieren

1. [CodeAtlas 0.3.0](../intellij/README.md) installieren. Die ältere Version 0.2 erkennt u. a. Dezimaloperationen und ausgewählte switch-Ausdrücke noch nicht.
2. **Diese** [pom.xml](pom.xml) als Maven-Projekt öffnen, JDK 21 auswählen und alle zehn Module importieren. Für den ersten Build werden die Abhängigkeiten über Maven geladen.
3. Im Terminal im Verzeichnis `demo` mit `mvn clean verify` bauen. MapStruct erzeugt die Implementierung für das Ereignis. Die Konsole zeigt beim absichtlichen Neustarttest einen Fehler mit `RESTART_DEMO`. Maßgeblich sind die abschließenden Testergebnisse.
4. In `Beitrag.java` den Cursor auf die **Deklaration** von `annualPremium` setzen. Rechtsklick → **CodeAtlas → Trace Attribute → Herkunft**. Bei mehreren Pfaden die Schreibstelle in `setAnnualPremium` wählen. Einer der Pfade führt über `installment` zu `premiumCents`, der zweite über `paymentsPerYear` zu `frequencyCode`.
5. In `HostBeitrag.java` bei `premiumCents` die Gegenrichtung **Verwendung** ausprobieren. Die weitere Wirkung auf die Prüfflagge untersuchen. Klicks auf die Knoten öffnen die Quellstellen. Testklassen, Vorschau und bewusst fehlerhafte Übungsfälle können im IDE-Projekt zusätzliche Wege erzeugen.

### Die erste fachliche Frage

Warum stehen für Vertrag **004711** im Ziel 1.481,40 EUR Jahresbeitrag?

| Quelle | Verarbeitung | Wert im Ziel |
| --- | --- | --- |
| BEITRAG.BEITR_CT = 000012345 | Dezimalpunkt zwei Stellen nach links | Beitrag.installment = 123.45 |
| BEITRAG.ZAHL_W = M | Monatlich, zwölf Raten | Beitrag.paymentsPerYear = 12 |
| Beide Felder | 123,45 × 12 | Beitrag.annualPremium = 1481.40 |
| VERTRAG.STATUS = A und Jahresbeitrag | Aktiv und mindestens 2.500,00 in Vertragswährung | Vorgang.reviewRequired = false |

Die letzte Regel ist eine frei gewählte Beispielregel. Ein reales Projekt müsste die fachliche Freigabe und den Versionsstand jeder Zuordnung separat dokumentieren.

## Den Job starten

JDK 21 und Maven 3.9 oder IntelliJ mit entsprechender Konfiguration verwenden. Alle folgenden Befehle laufen im Verzeichnis `demo`. Alternativ die [MigrationApplication](app/src/main/java/lab/migration/app/MigrationApplication.java) direkt in IntelliJ ausführen.

```bash
mvn clean verify
java -jar app/target/app-1.0.0.jar
java -jar app/target/app-1.0.0.jar --demo.crash=true
```

Der erste Aufruf läuft mit Chunkgröße 2. Er liest acht Verträge, schreibt fünf, protokolliert zwei Ablehnungen und filtert einen archivierten Vertrag. Die Nummer 00-4717 provoziert genau einen temporären Fehler. Der zweite Aufruf erzeugt zusätzlich einen absichtlichen Abbruch und startet dieselbe Jobinstanz innerhalb desselben Prozesses erneut. Drei Verträge sind dann bereits gespeichert. Die wiederholten Leseversuche zählen mit. Zehn Lesevorgänge bedeuten hier acht Verträge in der Eingabe. Bei Prozessende geht die H2-Datenbank verloren.

| Host-Vertrag | Soll-Ergebnis |
| --- | --- |
| 00-4711 | Zwei Risiken mit zusammen drei Deckungen, führende Nullen bleiben erhalten, offenes Ende, Monatsrate |
| 00-4712 | Ruhend, EUR als Standard, kein Vermittler, zwei Deckungen, Hausrat ohne Selbstbehalt |
| 00-4713 | Fehler INVALID_DATE, da der 29.02.2023 ungültig ist |
| 00-4714 | Jahresbeitrag genau 2.500,00 und Prüfkennzeichen gesetzt |
| 00-4715 | Fehler UNKNOWN_PRODUCT bei Sparte 99 |
| 00-4716 | Archivstatus X wird ohne Reject herausgefiltert |
| 00-4717 | Temporärer Fehler, anschließend erfolgreicher Import |
| 00-4718 | Aktiver Vertrag mit Revision 4 |

### REST-Vorschau und Datenbankvergleich

```bash
java -jar app/target/app-1.0.0.jar --spring.main.web-application-type=servlet --server.port=18412
```

In einem zweiten Terminal nach der Ausgabe von RunSummary die folgenden Befehle ausführen.

```bash
curl http://127.0.0.1:18412/run
curl http://127.0.0.1:18412/rejects
curl http://127.0.0.1:18412/policies/004711
curl -H "Content-Type: application/json" --data-binary @example.json http://127.0.0.1:18412/preview
```

Der Server bindet standardmäßig an die Loopback-Adresse. Die Vorschau nimmt ein vollständiges HostPolicy-Objekt mit beliebig vielen Risiken und Deckungen entgegen, ruft denselben Assembler auf und speichert nichts. Für unvollständige JSON-Objekte gibt es keine allgemeine Eingabeprüfung. Die Preview liest die Ein- und Ausgabewerte über [TraceSnapshot](mapping/src/main/java/lab/migration/mapping/TraceSnapshot.java) aus. Die Regelbezeichnungen sind dort hinterlegt. Das ist keine dynamische Instrumentierung des Aufrufstapels. Nur synthetische Daten verwenden.

### Feldvergleich reproduzieren

```bash
python3 check_lineage.py
```

Das Skript benötigt Python ab 3.10, JDK 21, das zuvor gebaute Boot-JAR und den übergeordneten CodeAtlas-Checkout. Es scannt die Java-Hauptquellen ohne Tests und ohne generierte Klassen. Die Bibliotheken liest es aus dem lokalen JAR. Anschließend öffnen:

- `target/lineage/Vertragsmigration.html` zeigt alle 20 Attribute mit Sollwerten, statischen Quellen und Quelltextlinks.
- `target/lineage/architecture.html` enthält den vollständigen CodeAtlas-Graphen.
- `target/lineage/comparison.json` eignet sich für einen maschinellen Soll-Ist-Vergleich.

**Messgrenze** · Das Skript folgt allen Wertkanten von den Schreibstellen der Zielobjekte rückwärts bis zu den gelesenen Komponenten der Host-Segmente. Es vergleicht Mengen aus Objekt und Attribut, keine vollständigen Pfade oder deren Reihenfolge. Auch unaufgerufene Übungsklassen können zusätzliche Pfade beitragen. Ein Treffer beweist weder korrekte Berechnungen noch eine bestimmte Laufzeitausführung. CodeAtlas verfolgt keine einzelnen Listenelemente. Die Zuordnung je Risiko und Deckung belegen die Maven-Tests und der Wertevergleich. Der IDE-Test prüft die Mapping-Klassen isoliert.

Das CSV-Layout und die JPA-Spalten stehen in der Referenzmatrix. Der Vergleich nutzt die mitgelieferten [Vorschauwerte](evidence/preview.json) und [gespeicherten Werte](evidence/policy.json) aus dem Demo-Lauf. Nach fachlichen Änderungen die Daten über die beiden REST-Endpunkte frisch erheben und die Referenz erst nach Prüfung aktualisieren. Die Maven-Tests erzeugen die Datenbank bei jedem Lauf neu.

### Größere Mengen

```bash
java -jar app/target/app-1.0.0.jar --generate portfolio.csv 10000
java -Xmx512m -jar app/target/app-1.0.0.jar --demo.input=portfolio.csv --demo.chunk=250
```

Der Generator verweigert das Überschreiben vorhandener Dateien und erzeugt eindeutige Schlüssel. Im Testlauf wurden alle 10.000 Verträge geschrieben und 10.000 Nachrichten vom Mock bestätigt. Das ist ein Funktionstest. Für produktive Volumina müssen Speicher, Transaktionszeiten und Wiederanlauf mit einer geeigneten persistenten Datenbank separat gemessen werden.

## Architektur und bewusste Grenzen

| Maven-Modul | Verantwortung |
| --- | --- |
| domain | Host-Segmente, Ereignisverträge, Zähler und Fehler |
| host | Streaming-Reader, Satzarten, Gruppierung je Vertrag, Zeilennummern, Generator |
| rules | Konvertierung, fachliche Prüfungen und Archivfilter |
| storage | JPA für Vertrag und seine sechs Teilobjekte, Reject und Outbox |
| mapping | Eine Methode je Zielobjekt mit expliziten Settern, MapStruct für das Event |
| events | Ereignisschlüssel, Nutzdaten und Kafka MockProducer |
| processing | Processor, Writer, Fehlerplan und SkipListener |
| job | Chunk-Transaktionen, Restart, Versand und Mengenabgleich |
| api | REST-Abfragen und schreibfreie Vorschau |
| app | Spring Boot, Demo-Daten, Tests und isolierte Architekturfehler |

Ein Chunk speichert Vertrag und Outbox in derselben Transaktion. Erst nach beendetem Import verarbeitet ein zweiter Step die Outbox in Gruppen bis 100. Das Kafka-Testdouble verwirft die Historie nach Bestätigung. Es gibt keinen Broker und keine garantierte Exactly-once-Zustellung. Die Demo erwartet höchstens einen Datensatz pro normalisierter Vertragsnummer. Der Mengenabgleich erkennt zusammengefallene Schlüssel erst nach dem Import. Strukturell fehlerhafte Dateien stoppen den Job, etwa eine Deckung ohne vorheriges Risiko. Fachfehler vom Typ BadRecord dürfen bis zum Skip-Limit von 100 auftreten. Das Postleitzahlenformat ist hier bewusst auf fünf Stellen beschränkt.

Die drei Klassen mit Präfix Legacy im Modul app sind absichtlich fehlerhaft und weder Beans noch Teil des Importjobs. Sie ermöglichen die Unterscheidung zwischen statisch möglichem Pfad und tatsächlich genutztem Ablauf.
