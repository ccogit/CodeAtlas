# Eine Migration spezifizieren

In IntelliJ das Java-Projekt öffnen, die Indexierung abwarten und im Toolfenster CodeAtlas **Migration** wählen. Die Ansicht arbeitet lokal. Im Browser steht sie über **Im Browser öffnen** zur Verfügung.

## Vom Vertrag zum Sollwert

1. **Objekte** nach Quelle oder Ziel filtern. Die Hierarchie bietet Einstiegspunkte über die Klassen. Bei einer Beziehung zeigen die Details Kardinalität, Join-Spalte, Schlüssel und Feldtyp. Aus einem Java-Container abgeleitete Kardinalitäten sind Strukturhinweise. Die Datenbank kann andere Einschränkungen enthalten.
2. **Lesezugriffe** nach einem SQL-Ausdruck, einer Tabellenspalte oder einem Segment durchsuchen. Die Demo zeigt den Dateikopf und den Konstruktorparameter für die Deckungssumme. Ein Kommentar neben dem Argument ist als Hinweis gekennzeichnet.
3. **Mapping** nach `insuredSum` filtern und die Zeile öffnen. Von hier zu Decoder, Quell- und Zielfeld oder Regel springen. Über **Migration** im Kopf des Code-Explorers zurückkehren. Bei vorhandenen [Laufzeitbelegen](batch-trace.md) lassen sich Schlüssel, Rohwerte und gespeicherte Werte vergleichen.
4. Eine Leseanweisung, das gewünschte Ziel, Sonderfälle, fachliche Entscheidungen, Workshopfragen und unabhängige Testwerte eintragen. **+ Zuordnung** ergänzt manuelle Vorgaben. Die Analyse bleibt im Export neben den Vorgaben erhalten. Ein gesetzter Bearbeitungsstand ist eine Benutzeraussage.
5. **Regeln** enthält Entscheidungszweige, Fundstellen und verknüpfte Mappings. Die Zeilen folgen der Reihenfolge im Quelltext. Bedingte Rückgaben und Ausnahmen werden berücksichtigt. Aufrufbeziehungen aus Testcode zeigen einen Testbezug. Ob die Tests einen bestimmten Zweig prüfen oder bestanden haben, bleibt offen.
6. Unter **Spezifikation** einen Vergleichsstand setzen und später **Qualität** öffnen. Ergänzte, geänderte und entfallene Zuordnungen erscheinen neben Hinweisen zu offenen Quellen, Zielspalten, Pflichtfeldern, Längen und Mehrfachzuordnungen. Die Mapping-Details nennen weitere Ziele derselben Quelle. Der Vergleich umfasst die erkannten Regeln und Feldzuordnungen. Er ist kein vollständiger semantischer Versionsvergleich.
7. **Excel** oder **Markdown** exportiert den gesamten Stand unabhängig vom Filter. Die 13 Abschnitte enthalten unter anderem das Objekthandbuch, die Lesezugriffe, die Mappingmatrix, Entscheidungen, Verarbeitungsreihenfolge, Sonderfälle, Risiken, Workshopfragen und Testentwürfe.

## Aufbewahrung und Grenzen

Die IDE speichert Eingaben in den Projekteinstellungen des jeweiligen Benutzers, der externe Browser im lokalen Speicher. Zwischen beiden Umgebungen über **JSON sichern** und **JSON ergänzen** übertragen. Bereits lokal belegte Felder haben Vorrang. Die JSON-Datei enthält den Bearbeitungsverlauf und gegebenenfalls den Vergleichsstand. Für eine gemeinsame Versionshistorie freigegebene JSON-Stände in die eigene Versionsverwaltung übernehmen. Beim Wegfall eines Mappings bleiben frühere Einträge im JSON und werden unter Qualität gemeldet. Die Dateien können Quelltext und fachliche Daten enthalten.

Die Bestandsaufnahme verwendet die im IntelliJ-Projekt sichtbaren Java-Dateien. Die Zahlen beziehen sich auf erfasste Zuordnungen. Es gibt keinen Abgleich mit einem vollständigen produktiven Datenbankschema. Dynamische SQL-Erzeugung, komplexe Schleifen, Reflection, generierte Mapper und indirekte Framework-Aufrufe können Lücken verursachen. Die Hierarchie zeigt bis zu 100 Knoten über maximal sechs Beziehungsebenen je Einstieg. Ein fehlender Schreibpfad ist eine Prüffrage. Bei mehreren Steps muss die fachliche Ausführungsreihenfolge geprüft werden. Der Katalog führt keine Simulation aus.
