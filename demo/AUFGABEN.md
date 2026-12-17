# 16 Übungen zur Vertragsmigration

Öffne das [Demoprojekt](README.md) in IntelliJ. Starte an der Java-Deklaration und überprüfe die Antwort über die Fundstellen. Für Laufzeitfragen verwende zusätzlich die Maven-Tests und REST-Ausgaben. Jeder Prüfpunkt hat ein bekanntes Soll-Ergebnis.

| Nr. | Einstieg und Aufgabe | Soll-Ergebnis |
| --- | --- | --- |
| 1 | MigrationJob → Show Call Graph. Welche Steps gibt es? | importPolicies vor publishEvents. Die Builder-Konfiguration belegt die Reihenfolge. Die automatisch aufgerufenen Methoden von Reader, Processor und Writer anhand der Bean-Bindungen kontrollieren. |
| 2 | Vertrag.policyNumber → Herkunft. Warum bleibt eine führende Null? | VERTRAG.VTR_NR → HostVertrag.contractNo → trim, Bindestrich entfernen, Großschreibung → setPolicyNumber. Die Zeichenkette 004711 wird nie in eine Zahl umgewandelt. |
| 3 | Partner.holderId → Herkunft. Was ist der Unterschied zur Vertragsnummer? | PARTNER.KD_NR = 00008 ergibt PH-00008. Es besteht kein fachlicher Wertfluss von VTR_NR zur Kundennummer. |
| 4 | Vertrag.plan → Herkunft. Reicht TARIF aus? | SPARTE 01 ergibt MOTOR, TARIF k1 ergibt K1. Zusammen entsteht MOTOR-K1. |
| 5 | Vertrag.expiryDate → Herkunft. Welche zwei Sonderwerte gibt es? | ABLAUF 99991231 und 00000000 werden null. Die konkrete Zweigbedingung in ExpiryDateRule nachlesen. |
| 6 | Vertrag.effectiveDate und GET /rejects vergleichen. | BEGINN 20230229 scheitert. Der Vertrag ab Dateizeile 29 erhält INVALID_DATE. 20240229 ist gültig. |
| 7 | Beitrag.annualPremium → Herkunft. Welches Feld fehlt, wenn nur der Betrag betrachtet wird? | ZAHL_W zusätzlich zu BEITR_CT. 000012345 Cent und M ergeben 1.481,40 EUR. |
| 8 | HostBeitrag.frequencyCode → Verwendung. Welche Zielwerte hängen daran? | Beitrag.paymentsPerYear, Beitrag.annualPremium und Vorgang.reviewRequired. Ein Jahresbeitrag verändert die Ratenhöhe nicht rückwirkend. |
| 9 | Vorgang.reviewRequired → Herkunft. Welche zwei Host-Objekte wirken mit? Prüfe exakt den Grenzwert. | HostVertrag (STATUS) und HostBeitrag (BEITR_CT, ZAHL_W) wirken zusammen. 004714 ist aktiv und erreicht exakt 2.500,00. Das Ergebnis ist true. |
| 10 | Beitrag.currency, Partner.brokerId und Selbstbeteiligung.deductible für 004712 prüfen. | Leere Währung wird EUR, Vermittler 000000 wird null und der leere Selbstbehalt der Hausratdeckung wird 0.00. Die Standards sind verschieden. |
| 11 | ContractProcessor.process → Show Call Graph. Warum fehlt 004716? | ArchiveFilter erkennt X und der Processor gibt null zurück. Das ist ein Filterfall, keine Ablehnung. |
| 12 | PolicyWriter.write untersuchen. Wo landen die Daten nach der Zuweisung? | VertragRepository speichert den Vertrag. Kaskaden schreiben Vorgang, Partner, Risiko, Beitrag, Deckung und Selbstbeteiligung in eigene Tabellen. Der EventMapper erzeugt die vier Ereignisfelder. Die Outbox enthält für 004711 den Schlüssel 004711:3. Den generierten Mapper nach dem Maven-Build separat öffnen. |
| 13 | PublishPage.send untersuchen. Gibt es eine Kafka-Verbindung? | LocalKafka setzt MockProducer ein. Kein Broker. Der zweite Step markiert Outbox-Einträge erst nach dem Senden. Ein Abbruch zwischen Senden und Commit könnte Duplikate verursachen. |
| 14 | Job mit --demo.crash=true starten. Wie viele Verträge entstehen? | Drei bereits gespeichert, nach Restart insgesamt fünf, zwei Rejects und fünf bestätigte Ereignisse. Zwei Ausführungen derselben Jobinstanz. Die Eingabe wird teilweise erneut gelesen. |
| 15 | LegacyRate → Show Dependencies und LegacyImport.bypass untersuchen. | LegacyRate und LegacyReview bilden einen Zyklus. Sie nehmen immer zwölf Raten und vergleichen mit > statt >=. LegacyImport schreibt direkt am Assembler vorbei. Keiner dieser Pfade wird im Demo-Job verwendet. |
| 16 | Deckung.insuredSum → Herkunft und GET /policies/004711 vergleichen. Wie viele Werte gibt es? | Statisch ist HostDeckung.sumCents die einzige Quelle, zur Laufzeit gibt es drei Werte. Risiko 1 hat die Deckungen FULL und LIABILITY, Risiko 2 nur LIABILITY. |

## Eigene Gegenprobe

Ändere ausschließlich in einer Kopie von example.json die Zahlweise von M auf J. Sende die Kopie an POST /preview. Der Jahresbeitrag muss von 1481.40 auf 123.45 sinken. Die Ratenhöhe bleibt 123.45. GET /policies/004711 muss weiterhin 1481.40 liefern, weil die Vorschau keine Daten schreibt.

Für eine echte Migration bietet sich dieselbe Prüfreihenfolge an. Pro Zielattribut die fachlich freigegebenen Quellfelder und Sonderfälle festhalten, statische Kandidaten prüfen und Werte ausgewählter Testverträge nach dem tatsächlichen Schreiben vergleichen. Fehlende und unerwartete Quellfelder getrennt untersuchen.
