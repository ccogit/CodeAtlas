# CodeAtlas – Open-Source-Werkzeuge und Integrationsstand

Stand 17. Dezember 2026 · [Geprüfter Quellstand f1fa332](https://github.com/ccogit/CodeAtlas/tree/f1fa33215ae735d60c91627b0001b8b68e12540e) · IntelliJ-Plugin 0.4.0

**Für Vertragsmigrationen hat die Verbindung der Spring-Batch-Schritte die höchste fachliche Priorität.** CodeAtlas kann bereits rückwärts von einer Zuweisung im Zielmodell zu gelesenen Java-Feldern navigieren. Für die vollständige Herkunft fehlen noch durchgängige Nachweise von der Position im Host-Datensatz über die vom Framework aufgerufenen Methoden bis zum tatsächlich geschriebenen Zielwert.

Die Bestandsaufnahme beruht auf dem [Implementierungsplan](../PLAN.md), dem Quellcode und der dokumentierten Demo. Sie beschreibt die Einbindung in CodeAtlas. Eine Bibliothek im Beispielprojekt oder ein kompatibles Exportformat allein zählt nicht als Einbindung in die Analyse.

## 1. Ursprünglich betrachtete Werkzeuge

| Werkzeug | Status | Aufgabe und heutige Umsetzung |
| --- | --- | --- |
| [Spoon](https://github.com/INRIA/spoon) | Nicht eingebunden | Quelltext und Syntaxbaum. Heute übernehmen die Java-Compiler-API und IntelliJ PSI diese Aufgaben. |
| [SootUp](https://github.com/soot-oss/SootUp) | Nicht eingebunden | Bytecode, Kontrollfluss und Aufrufziele. Der aktuelle Scanner wertet Java-Quelltext aus. |
| [jQAssistant](https://github.com/jQAssistant/jqassistant) | Alternative, nicht eingebunden | Strukturinformationen und projektübergreifende Graphabfragen. |
| [Neo4j](https://github.com/neo4j/neo4j) | Option, nicht eingebunden | Persistenter Graphspeicher für komplexe Abfragen. Die CLI nutzt SQLite. |
| [Archify](https://github.com/tt-a1i/archify) | Experimenteller Export | [graph.py](../graph.py) erzeugt Architektur- und Datenfluss-JSON. Der Archify-Renderer ist nicht eingebettet. Die externe Validierung ist offen. |
| [Cytoscape.js](https://github.com/cytoscape/cytoscape.js) | Nicht eingebunden | Interaktive Graphnavigation. Derzeit übernimmt das der eigene SVG-Viewer. |
| [ELK.js](https://github.com/kieler/elkjs) | IntelliJ 0.5.0 | ELK.js 0.10.0 ordnet fokussierte Wertflüsse bis 32 Knoten offline an. Die SVG-Ansicht bleibt für Navigation und Export erhalten. |
| [SQLite](https://github.com/sqlite/sqlite) | In der CLI integriert | Lokale Speicherung von Knoten, Kanten und Metadaten in `.atlas/index.sqlite`. |

## 2. Tatsächlich eingesetzte Komponenten

| Komponente | Einsatz | Nachweis |
| --- | --- | --- |
| OpenJDK Compiler API | Symbolauflösung und Syntaxbaum in der CLI | [Atlas.java](../Atlas.java) |
| Python und SQLite | CLI, Index, Pfadsuche und Export | [codeatlas](../codeatlas) |
| IntelliJ PSI und Projektindizes | Eigenständige Analyse im Plugin | [Analyzer.kt](../intellij/src/main/kotlin/Analyzer.kt) |
| Kotlin und Gradle | Plugin-Implementierung, Build und lokale Tests | [build.gradle](../intellij/build.gradle) |
| Gson | Serialisierung der Analyseergebnisse im Plugin | [Analyzer.kt](../intellij/src/main/kotlin/Analyzer.kt) |
| JCEF | Eingebetteter Browser. Ohne JCEF öffnet sich der Graph im Standardbrowser. Die IDE bietet zusätzlich eine Quellliste. | [Plugin-Dokumentation](../intellij/README.md) |
| Eigener SVG-Viewer | Suche, Fokus, Herkunft, Verwendung, Pfade und Darstellung | [viewer.html](../viewer.html) |
| Eigene Datenflussanalyse | Getrennte Implementierungen für CLI und Plugin mit gemeinsamen Regeln für Bibliotheksaufrufe | [conversions.txt](../conversions.txt) |
| Playwright und Chromium | Lokale Browsertests | [browser.py](../tests/browser.py) |

**Abgrenzung zur Demo.** Die [Beispielanwendung](../demo/README.md) nutzt Spring Boot, Spring Batch, JPA, H2, MapStruct und einen Kafka-MockProducer. Eine Demo mit diesen Komponenten belegt noch keine automatische Analyse ihrer gesamten Laufzeitsemantik.

## 3. Abdeckung der Attributverfolgung

| Fragestellung | Status | Fachliche Grenze |
| --- | --- | --- |
| Wo wird das Zielattribut gesetzt? | Vorhanden | Direkte Feldzugriffe, Zuweisungen und aufgelöste Setter mit Quellpositionen. |
| Woher kommen die Werte? | Teilweise | Methodenparameter, Rückgaben und einfache Objektbezüge. Dynamische Bindung und getrennte Einstiegspunkte können Pfade unterbrechen. |
| Welche Berechnung findet statt? | Teilweise | Ausgewählte String-, BigDecimal-, Zahlen- und Datumsoperationen. |
| Unter welchen Bedingungen gilt eine Regel? | Teilweise | Alternativen und einfache switch-Ausdrücke. Keine vollständige Auswertung aller möglichen Pfadbedingungen. |
| Welche Datenbankspalte wird beschrieben? | Teilweise | Explizite JPA-Mappings und bestimmte Repository-Aufrufe. Ein Datenbank-Commit lässt sich so nicht bestätigen. |
| Wie hängen Reader, Processor und Writer zusammen? | Teilweise umgesetzt | [CodeAtlas 0.6.0](batch-trace.md) ordnet direkte StepBuilder-Ketten zu und importiert konfigurierte JDBC-Belege. |
| Wie entstehen generierte Zuweisungen? | Offen | Eigene Modelle für MapStruct und Lombok fehlen. |
| Wie gelangt ein Host-Feld in das Java-Modell? | Offen | Allgemeine Erkennung von Copybooks, Feldpositionen und Host-Kodierungen fehlt. |
| Wohin schreibt SQL außerhalb von JPA? | Offen | Durchgängige SQL- und JDBC-Analyse fehlt. |
| Welche Auswirkungen hat eine Änderung? | Teilweise | Vorwärtssuche vorhanden. Vollständige Folgen über Framework- und Systemgrenzen bleiben offen. |
| Kann CodeAtlas eine Host-Ziel-Matrix automatisch erzeugen? | Offen | Die Demo vergleicht den Graphen mit einer manuell definierten Referenzmatrix. |

### Aussagekraft der 18 von 18 Treffern

Im [Demofall](../demo/AUFGABEN.md) stimmten die ermittelten Mengen der gelesenen `HostPolicy`-Komponenten für alle 18 Zielattribute mit der [Referenzmatrix](../demo/lineage.csv) überein. Das [Prüfskript](../demo/check_lineage.py) bewertet Quellmengen. Es prüft weder die Reihenfolge aller Transformationen noch jeden möglichen Laufzeitpfad.

Beispielsweise hängt `Policy.annualPremium` von `premiumCents` und `frequencyCode` ab. Ob die Cent-Umrechnung korrekt ist und für monatliche Zahlung wirklich zwölf Raten angesetzt werden, muss ein Wertetest belegen. CSV-Positionen und gespeicherte Werte sind gesondert zu prüfen.

## 4. Priorisierung für die Weiterentwicklung

Die Reihenfolge ist eine Empfehlung. Vor jeder neuen Abhängigkeit sollte ein Vergleich mit dem bestehenden CodeAtlas zeigen, welche bislang fehlenden Pfade oder Darstellungsmöglichkeiten sie ergänzt.

| Priorität | Arbeitspaket | Abnahmekriterium |
| --- | --- | --- |
| P1 | Spring-Batch-Regeln in CodeAtlas | Reader, Processor und Writer desselben Steps verbinden. Zwei Steps mit gleichen Datentypen dürfen keine falschen Querverbindungen erzeugen. |
| P1 | SootUp erproben | Aufrufziele und Wertpfade an kompilierten Klassen gegen bekannte Sollpfade prüfen. Unklare Quellzuordnungen sichtbar machen. |
| P1 | ELK.js und Cytoscape.js vergleichen | Gleiche große Teilgraphen gegen den SVG-Viewer testen. Lesbarkeit, Bedienzeiten, Offline-Betrieb und Quellnavigation bewerten. |
| P2 | jQAssistant und Neo4j evaluieren | Modulübergreifende Herkunfts- und Auswirkungsabfragen gegen den SQLite-Index messen. Zusätzlichen Betriebsaufwand dokumentieren. |
| P2 | Spoon evaluieren | Prüfen, ob die Quellauflösung bei generierten oder komplexen Zuweisungen gegenüber PSI und Compiler-API messbar genauer wird. |
| P3 | ArchUnit und ClassGraph prüfen | Architekturregeln und zusätzliche Classpath-Informationen nur für nachgewiesene Lücken ergänzen. |

Weitere diskutierte Alternativen ohne aktuelle Integration sind [JavaParser](https://github.com/javaparser/javaparser) für Syntax und Symbolauflösung, [Graphviz](https://graphviz.org/) für Layout, [D3.js](https://github.com/d3/d3) für individuelle Visualisierungen und [Mermaid](https://github.com/mermaid-js/mermaid) für Diagrammexport. Mermaid-Diagramme in der Dokumentation sind unabhängig vom Produktbetrieb.

**Nächster fachlicher Test** · An einem anonymisierten Migrationsausschnitt für jedes Zielfeld die freigegebenen Quellfelder, die fachliche Regel, mindestens einen Sonderfall und den erwarteten gespeicherten Wert festhalten. Fehlende Quellen, unerwartete Quellen und falsche Zielwerte getrennt zählen. So wird sichtbar, ob die nächste Verbesserung beim Lesen des Host-Formats, in der Java-Analyse oder beim Nachweis der Persistenz ansetzen muss.
