# Vom Decoder bis zum Commit

## Demo ausführen

Im Ordner `demo` mit JDK 21 und Maven ausführen.

```sh
mvn -pl app -am -Dtest=BatchEvidenceTest -Dsurefire.failIfNoSpecifiedTests=false test
```

Danach in IntelliJ mit CodeAtlas 0.6.0 das Feld `HostDeckung.sumCents` oder `HostDeckung.coverageCode` über **Trace Attribute** öffnen. Bei einem neuen Lauf die Aktion erneut ausführen. In der Zeile **Spring Batch** einen Schlüssel wählen, etwa `004711/1/FULL`. Zeile 15 enthält 2500000 Cent, die Zielzeile 25000.00. Die Java-Karten zeigen den aktuellen statischen Pfad. Der Zeitstempel bezeichnet den zurückgelesenen Lauf. Die H2-Testdatenbank wird beim Beenden geschlossen.

## Anderes Projekt anschließen

1. [CommitTrace.java](../demo/job/src/main/java/codeatlas/batch/CommitTrace.java) in den Java-Quellbaum übernehmen. Getestet mit Java 21, Spring Batch 5, Spring JDBC und Spring Transactions. Für jeden synchronen Chunk-Step einen eigenen Beobachter erstellen. Im StepBuilder mit `step.listener((Object) observer)` registrieren. Die Annotationen am Listener erfassen Prozessorausgabe sowie den Chunk vor und nach dem Schreiben.
2. Dem Konstruktor JdbcTemplate, Transaktionsmanager, eine Funktion von Eingabe und Ausgabe auf eine Liste von `Probe` und einen Empfänger für `Observation` geben. Auch mehrere Zielzeilen pro Item sind möglich. Eine Probe enthält die Quellposition, die beiden vollqualifizierten Feldnamen im Format `package.Klasse#feld`, die Zielspalte, den fachlichen Schlüssel, Eingangswert, erwarteten Prozessorwert und eine parametrisierte SELECT-Abfrage samt Parametern. Die erste Ergebnisspalte muss den Zielwert für genau diesen Schlüssel liefern. Den erwarteten Wert niemals zur Auswahl der Zeile benutzen. Bei JPA muss der Spaltenname mit der expliziten Table/Column-Zuordnung übereinstimmen.
3. Für Originalwerte im Decoder das gelesene Segment und die erzeugte Instanz verknüpfen. Das [Beispiel](../demo/app/src/test/java/lab/migration/app/BatchEvidenceTest.java) prüft beide Felder gegen die gelesenen Positionen, ordnet über Objektidentität zu und verwendet für die Zieldaten Vertrag, Risikonummer und Deckungsart. Die Zuordnung im Beispiel lebt für den kleinen Testlauf. Bei großen Jobs Einträge nach Abschluss freigeben. Namen, Schlüssel und SQL sind projektspezifisch. Der Listener enthält keine Vertragsklassen.
4. Die Beobachtungen eines Laufs als UTF-8-JSON-Array mit den Record-Komponenten von `Observation` nach `target/codeatlas-commits.json` schreiben. Das Plugin liest Dateien bis 8 MB im Projektstamm und in übergeordneten Maven- oder Gradle-Modulen der Step-Konfiguration. Pro Lauf die Datei ersetzen. Schlüssel, Eingabe- und Zielwerte stehen im Klartext in JSON und Browserexport. Nur freigegebene Testdaten oder maskierte Ausgaben verwenden.
5. Als statische Voraussetzung braucht das Plugin eine Methode mit Rückgabetyp Step und eine zusammenhängende `new StepBuilder("name", ...).…reader(...).processor(...).writer(...)`-Kette mit auflösbaren konkreten Methoden. Es prüft die Aufrufpfade zu einem Decoder-Schreibzugriff und zu einem Feldfluss im Processor. Die Zuordnung erfolgt pro Builder. Doppelte Step-Namen im Projekt erhalten keine Laufzeitbelege. XML, dynamische Bean-Auswahl, rein interfacebasierte Callbacks und asynchrone oder verteilte Chunks sind nicht abgedeckt.

## Aussagekraft

Der Beobachter ist für instrumentierte Testläufe gedacht. Er führt pro Probe zwei zusätzliche Abfragen in separaten Transaktionen aus. Der Pool braucht dafür eine freie Verbindung. Fehler im Binding oder in der Vorabfrage können den Testlauf abbrechen. Rollbacks lösen kein afterCommit aus. Nur tatsächlich an den Writer übergebene Ergebnisinstanzen werden berücksichtigt.

| Status | Beobachtung |
|---|---|
| INSERTED | Vor dem Writer keine Zeile, nach Commit genau eine Zeile mit passendem Wert |
| PRESENT | Vorher bereits Treffer, nach Commit genau ein passender Wert. Eine Änderung ist nicht bewiesen |
| MISMATCH | Zurückgelesener Wert weicht ab |
| MISSING / AMBIGUOUS | Keine oder mehrere Zeilen |
| UNVERIFIED | Rücklesen oder Vergleich fehlgeschlagen |

Die Zuordnung setzt stabile eindeutige Schlüssel und eine kontrollierte Datenbank ohne konkurrierende Änderungen an denselben Zeilen voraus. Die Abfragen belegen den beobachteten Datenbankzustand. Sie protokollieren keine einzelnen SQL-Statements. Die fachliche Richtigkeit der Umrechnung erfordert zusätzlich einen unabhängigen Sollwert. Ohne Laufdatei bleibt die Verbindung eine statische Hypothese.
