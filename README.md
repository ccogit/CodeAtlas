# CodeAtlas

**Lokaler Java-Explorer für Architektur und Attributflüsse · 0.4**

CodeAtlas liest Java-Quellcode mit der Compiler-API des JDK. Du kannst Module, Klassen, Methoden und einzelne Feldzugriffe untersuchen. Die Berichte funktionieren als lokale HTML-Dateien ohne Server, Cloud, KI oder CDN.

## Migrationsspezifikation in IntelliJ

[Plugin 0.7.0](intellij/dist/CodeAtlas-0.7.0.zip) installieren und im CodeAtlas-Toolfenster **Migration** wählen. Die [Anleitung](docs/migrationsspezifikation.md) führt vom Objektaufbau über Lesezugriffe und Feldzuordnungen bis zu fachlichen Entscheidungen und Abnahmetests. Die Ergebnisse lassen sich als Excel-Arbeitsmappe und Markdown exportieren.

## Beispiel – Vertragsmigration mit Spring Batch

Die [ausführbare Demo](demo/README.md) verarbeitet synthetische Host-Verträge in zehn Maven-Modulen. Starte mit [16 Analyseaufgaben](demo/AUFGABEN.md) oder der [Feldmatrix](demo/lineage.csv). Host-Satz und Zielmodell sind in fachliche Objekte gegliedert, darunter Vertrag, Vorgang, Risiko, Beitrag, Deckung und Selbstbeteiligung. Ein Vertrag kann mehrere Risiken mit je mehreren Deckungen haben. Der Vergleich prüft alle 20 Zielattribute gegen eine vorab definierte Menge an Host-Feldern. Eingabeformat und Persistenz werden zusätzlich getestet.

## IntelliJ IDEA

Das [native Plugin](intellij/README.md) ergänzt die CLI. Es nutzt die Java-Indizes von IntelliJ und benötigt weder Python noch einen CLI-Scan. Im Editor ein Java-Feld auswählen und im Kontextmenü **CodeAtlas → Trace Attribute** anklicken. Der Graph erscheint direkt im Toolfenster oder auf Knopfdruck im Browser. Ein Klick auf einen Knoten im Toolfenster öffnet die Quellstelle.

## CLI in zwei Minuten ausprobieren

Voraussetzungen sind ein vollständiges JDK 21 mit `java` im PATH und Python ab 3.10 mit SQLite. Beide müssen lokal installiert sein. Für den Scanner sind keine Python-Pakete, keine Maven-Installation und kein Datenbankdienst erforderlich. Die Beispiele verwenden `python3`. Unter Windows kann dafür `py -3` verwendet werden.

```bash
git clone https://github.com/ccogit/CodeAtlas.git
cd CodeAtlas
python3 codeatlas scan fixtures/customer-flow --offline
python3 codeatlas validate
python3 codeatlas report --out report.html
python3 codeatlas trace --field 'api:demo.RegisterRequest#email' --direction downstream --out flow.html
python3 codeatlas trace --field 'persistence:demo.CustomerEntity#email' --direction upstream --out origin.html
```

Öffne **report.html** im Browser. Drücke **/**, suche nach **RegisterRequest#email**, wähle die Felddeklaration und klicke auf **Verwendung**. Mit **Pfad wählen** und einem Klick auf das Ziel lässt sich eine einzelne Route isolieren. Bei langen Pfaden die Karte ziehen oder **Einpassen** wählen. Klicke auf eine Verbindung für die zugehörigen Quellpositionen. **Direktlink** übernimmt die Auswahl in die Adresszeile. Zum Teilen benötigen Empfänger dieselbe HTML-Datei.

### Was im Beispiel sichtbar wird

| Station | Fundstelle |
| --- | --- |
| Eingang | [RegisterRequest.email](fixtures/customer-flow/api/src/main/java/demo/RegisterRequest.java) |
| Bereinigung | [CustomerService.normalize](fixtures/customer-flow/service/src/main/java/demo/CustomerService.java) mit trim und Kleinschreibung |
| Speicherung | [CustomerEntity.setEmail](fixtures/customer-flow/persistence/src/main/java/demo/CustomerEntity.java) und der modellierte Schreibvorgang in customers.email_address |
| Zweites Ziel | Audit.write erhält einen separat maskierten Wert. Ab dem Entity-Feld führt kein Pfad zum Audit. |

Das Beispiel verwendet lokale Annotationen und Interfaces als Testdoubles. Es führt weder einen Webserver noch eine Datenbank aus. Eine Maske im Beispiel illustriert eine Transformation und bietet keine Zusicherung über Anonymisierung.

## Eigenes Projekt

```bash
python3 codeatlas scan /pfad/zum/projekt --out .atlas --classpath '/pfad/a.jar:/pfad/classes'
python3 codeatlas report --index .atlas --view class --out klassen.html
python3 codeatlas trace --index .atlas --field 'modul:org.example.Customer#email' --direction both --out email.json
```

- Der Classpath ist optional. Trenne Einträge unter Windows mit einem Semikolon. Für externe Typen vorhandene JARs und Klassenverzeichnisse explizit angeben. Java-Quellen werden als UTF-8 gelesen.
- Der Scan führt keine Projekt-Builds oder Annotation Processors aus. Er liest rekursiv auch Tests, überspringt u. a. target, build, module-info.java und symbolisch verlinkte Dateien. Das nächste pom.xml oder build.gradle(.kts) bestimmt den Modulpfad. Das Root-Modul heißt `.`. Alle Quellen werden gemeinsam aufgelöst. Unterschiedliche Modul-Classpaths und doppelte vollqualifizierte Typen können zu Fehlermeldungen führen.
- `scan` erzeugt `.atlas/index.sqlite` und `.atlas/graph.json`. Identische Eingaben ohne expliziten Classpath verwenden den geprüften Index wieder. Änderungen oder `--force` lösen einen vollständigen Scan aus.
- `validate` prüft IDs, Kanten und Übereinstimmung der beiden Dateien. Auch bei gültigem Index die Compiler- und Analysehinweise lesen. Bei unvollständiger Typauflösung können Pfade fehlen.
- `report --view` unterstützt `architecture`, `class`, `method` und `flow`. Wechsel zwischen diesen Sichten ist im vollständigen Bericht möglich. Zyklische Gruppen stehen unter **Hinweise**.
- `trace --field` akzeptiert auch eindeutige Kurzformen. Bei Mehrdeutigkeit zeigt die CLI Alternativen an. Richtungen sind `upstream`, `downstream` und `both`. Die Suche startet an allen modellierten Wertstellen des Feldes. Für einen einzelnen Zugriff im Browser die konkrete Stelle auswählen.
- `trace --open` und `report --open` öffnen das Ergebnis direkt im Standardbrowser. Ohne `--out` liegt die Seite dann im Indexverzeichnis.
- `--depth 80` und `--limit 2000` begrenzen die Suche je Richtung. Der Viewer zeigt bis zu 180 Knoten gleichzeitig. Bei großen Projekten zuerst über die CLI eingrenzen. Der Index und die volle HTML-Ansicht werden derzeit vollständig in den Speicher geladen.
- Eine Ausgabedatei mit Endung `.json` enthält den nativen Graphen. Ein Trace enthält die ausgewählten Knoten und Kanten sowie projektweite Diagnosen. Exportdateien können interne Bezeichner, Dateipfade und Mappings enthalten. Vor einer Weitergabe prüfen.

## Analysemodell und Grenzen

Die Strukturansicht trennt Deklarationen, Modulabhängigkeiten, Typreferenzen in Methoden und Aufrufe von tatsächlichen Wertkanten. Die Flussanalyse verfolgt Zuweisungen, Parameter, Rückgaben, Aliase, Konstruktoren, Feldzugriffe und ausgewählte String-Operationen. Pro Aufrufkontext werden eigene Werte angelegt. IDs beziehen sich auf die konkrete Quellrevision und können sich nach Bearbeitungen ändern.

**Framework-Regeln** erkennen Annotationen nach Kurznamen. RequestBody und JsonProperty modellieren den Eingang. Explizite Table- und Column-Namen zusammen mit save an einem Repository liefern mögliche Speicherziele. Audit.write ist eine Beispielkonvention. Diese Regeln können auch bei gleichnamigen eigenen Typen greifen. Ein Speicherziel belegt keinen erfolgreichen Commit.

CLI und Plugin teilen [Regeln für Wertumwandlungen](conversions.txt). Diese modellieren mögliche Abhängigkeiten über Operanden und Empfänger bekannter Bibliotheksmethoden. Bei switch-Ausdrücken werden Schlüssel und mögliche Ergebnisse gemeinsam berücksichtigt. Mehrzeilige Blöcke mit yield sind noch offen.

Die Analyse ist begrenzt und pfadübergreifend. Sie folgt aufgelösten Methoden bis 14 Ebenen und einem Budget von 300 Aufrufprüfungen pro Einstieg. Rekursion, Reflection, dynamische Implementierungen, generierter Code, Collections, Verzweigungen und Ausnahmebehandlung können zu fehlenden oder überzähligen Verbindungen führen. Schleifen werden höchstens einmal berücksichtigt. Es gibt keine vollständige Fixpunkt-, Bytecode- oder Laufzeitanalyse. Globale Feldzustände werden nicht über unabhängige Einstiegspunkte hinweg verbunden. Unbekannte Aufrufe sind Grenzen. Das Fehlen eines Pfads ist kein Beweis, dass kein Datenfluss existiert.

## Archify

Der SVG-Viewer ist eine eigenständige Umsetzung. Die folgenden experimentellen Projektionen orientieren sich an [Archifys Datenflussbeispiel](https://github.com/tt-a1i/archify/blob/main/archify/examples/drilldown-api.dataflow.json) und [Architekturbeispiel](https://github.com/tt-a1i/archify/blob/main/docs/cases/mco-runtime.architecture.json).

```bash
python3 codeatlas report --archify --out project.architecture.json
python3 codeatlas trace --field 'api:demo.RegisterRequest#email' --direction downstream --archify --out email.dataflow.json
```

Die Projektion fasst parallele Kanten zusammen und kürzt Beschriftungen. Für Belegstellen die native Ansicht nutzen. Die Kompatibilität mit dem externen Archify-Validator ist noch nicht bestätigt.

## Lokale Tests

Im Repository-Stamm ausführen. Die Integrationstests schreiben ihre Ergebnisse unter `test-output/`. Für den zweiten Test ist Node.js erforderlich. Der optionale echte Browsertest setzt lokal installiertes Python-Playwright mit Chromium voraus.

```bash
python3 tests/check.py
node tests/navigation.cjs
python3 tests/browser.py
```

Die [ursprüngliche Planung](PLAN.md) beschreibt das langfristige Ziel. Ausstehend sind insbesondere vollständige Build- und Bytecode-Integration, inkrementelle Teilscans, umfassendere Framework-Regeln, der große Leistungsbenchmark sowie Präsentations- und Videoexport.
