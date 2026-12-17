# CodeAtlas – Implementierungsplan

**Status** · Entwurf vor Entwicklungsbeginn. Alle Befehle, Module und Abnahmekriterien beschreiben das geplante Produkt.

CodeAtlas soll große Java-Projekte lokal und ohne KI analysieren. Ausgehend von einem Modul, einer Methode oder einem einzelnen Attribut soll man nachvollziehen können, woher ein Wert stammt, was mit ihm geschieht und wo er verwendet oder gespeichert wird. Die interaktive Darstellung orientiert sich an [Archify](https://github.com/tt-a1i/archify).

## 1. Was die erste Version leisten muss

Eine Entwicklerin sucht nach `CustomerEntity.email`. CodeAtlas zeigt alle gleichnamigen Treffer mit Modul, Paket und Typ. Nach Auswahl des Feldes öffnet sich die Detailansicht mit zwei unabhängig bedienbaren Richtungen.

- **Herkunft** führt rückwärts von einer konkreten Schreibstelle zu allen bekannten Eingaben.
- **Verwendung** führt vorwärts von einem Wert zu Lesestellen, Änderungen und erreichbaren Zielen.
- **Pfad** verbindet zwei gewählte Punkte. Ein Klick auf eine Kante zeigt die verantwortliche Anweisung, Datei, Zeile, Methode, Analyseregel und mögliche Alternativen.
- **Abdeckung** zeigt fehlende Klassen, unbekannte Aufrufe, Annahmen und abgeschnittene Pfade. Kein gefundener Pfad ist nur innerhalb des untersuchten Modells aussagekräftig.

### Durchgängiger Abnahmefall

Ein kleines Maven-Projekt enthält die Module `api`, `service` und `persistence`. Ein HTTP-Endpunkt übergibt eine Anfrage an folgenden Service.

```java
void register(RegisterRequest input) {
    String raw = input.email();
    if (raw == null) return;
    String normalized = normalize(raw);
    CustomerEntity customer = new CustomerEntity();
    customer.setEmail(normalized);
    repository.save(customer);
    audit.write(mask(normalized));
}

String normalize(String value) {
    return value.trim().toLowerCase(Locale.ROOT);
}
```

| Station | Erwartetes Ergebnis |
| --- | --- |
| Quelle | JSON-Feld `email` des Request-Bodys → Record-Komponente `RegisterRequest.email` |
| Bedingung | Bei `null` endet der Pfad vor der Speicherung. Die Prüfung verändert den Wert nicht. |
| Verarbeitung | `raw` → Parameter `value` → `trim` → `toLowerCase` → Rückgabewert → `normalized` |
| Ziel A | Setter → `CustomerEntity.email` → `save` → modellierte Spalte `customers.email_address` |
| Ziel B | `normalized` → `mask` → Audit-Ausgabe. Die Maskierung betrifft nur diesen Zweig. |

Das Beispielprojekt liefert die Implementierungen von Setter und Maskierung, explizite JPA-Mappings und eine Regel für die Audit-Ausgabe. Die Rückwärtssuche ab der Spalte muss die Request-Komponente finden. Die Vorwärtssuche ab der Request-Komponente muss beide Ziele liefern. Vom Entity-Feld aus darf kein direkter Pfad zum Audit entstehen, weil der Audit-Aufruf die lokale Variable liest. Ein zweites Feld `BillingContact.email` bleibt ohne nachgewiesenen Datenfluss getrennt.

## 2. Archify als Referenz und mögliche Laufzeitkomponente

Zuerst den [Renderer und seine Eingabeformate](https://github.com/tt-a1i/archify/blob/main/archify/SKILL.md) an einer festen Commit-Version erproben. CodeAtlas erzeugt die strukturierten Eingaben regelbasiert. Weder ein Sprachmodell noch ein Agent oder API-Schlüssel soll für Scan, Darstellung oder Export nötig sein.

| Archify-Funktion | Umsetzung in CodeAtlas | Priorität |
| --- | --- | --- |
| Architecture, Data Flow | Modulkarte und Attributpfade mit Gruppierung und Detailansicht | MVP |
| Suche, Fokus, Upstream, Downstream, PATH | Tastatursteuerung, umkehrbare Navigation und Pfadauswahl | MVP |
| Teilbare Ansichten | Stabile Fragmente wie `#focus=<id>&reach=upstream` und `#route=<a>~<b>` | MVP |
| Eigenständiges HTML, Hell/Dunkel, Zoom | Offline-Bericht mit eingebetteten Ressourcen, Legende und SVG-Export | MVP |
| Validate, Preview, Deliver | Schema- und Referenzprüfung, lokale Vorschau, atomarer Austausch nach erfolgreicher Prüfung | MVP |
| LENS, MAP, Diagnose | Rollenvergleich, Übersichtskarte, Zyklen und Kopplung mit Fundstellen | Version 1 |
| Klasse, Sequenz, ERD, Workflow | Aus Typen, ausgewählten Aufrufpfaden, Mappings und Kontrollfluss ableiten | Version 1 |
| Präsentation, Story, Video | Aus einem gewählten Pfad eine schrittweise Erklärung erstellen, anschließend Videoexport prüfen | Ausbau |

**Entscheidung nach dem Prototyp** · Ein Adapter übersetzt ausgewählte Teilgraphen in Archifys Formate. Mitgelieferte Beispiele und der Abnahmefall müssen über `validate` und `deliver` ohne Netzwerk funktionieren. Prüfen, ob mehrere Kanten zwischen denselben Knoten, Quellbelege, Rücksprünge und stabile IDs erhalten bleiben. Bei fehlender Detailansicht zunächst einen eigenen Inspektor ergänzen. Falls die Integration Informationen verliert, einen TypeScript-Viewer mit Cytoscape.js und ELK.js einsetzen und den Archify-Export separat beibehalten. Vor Weitergabe Lizenz, NOTICE und Drittanbieterhinweise der gewählten Version prüfen.

Zustands-, Baum-, Zeitachsen- und Wasserfalldiagramme bleiben nachrangig. Zeitmessungen erfordern gesonderte Laufzeitdaten. Statische Aufrufpfade dürfen keine gemessene Ausführungsfolge suggerieren.

## 3. Technischer Aufbau

Vorschlag für den Start ist Java 21 als Laufzeit, Maven als erster Projektimport und ein lokaler CLI-Prozess. Die Java-Version je analysiertem Modul wird separat erfasst. Ein laufender Datenbankserver ist für den ersten Bericht nicht erforderlich.

```mermaid
flowchart TD
    A["Quellcode, Klassen und Build-Metadaten"] --> B["Projektimport und Symbolindex"]
    B --> C["Struktur und Aufrufgraph"]
    B --> D["Kontrollfluss und Wertdefinitionen"]
    C --> E["Methodenübergreifender Datenfluss"]
    D --> E
    F["Framework-Regeln"] --> E
    E --> G["Versionierter lokaler Graph"]
    C --> G
    G --> H["Abfragen und Teilgraphen"]
    H --> I["Archify-Adapter und HTML-Bericht"]
```

| Vorgesehenes Modul | Verantwortung |
| --- | --- |
| `atlas-project` | Module, Source Roots, generierte Quellen, Classpath, JDK und fehlende Artefakte inventarisieren. Vorhandene Build-Ausgaben verwenden. Build-Skripte nur auf ausdrückliche Anforderung ausführen. |
| `atlas-java` | Spoon für Quellpositionen und aufgelöste Java-Symbole erproben. Für Kontrollfluss und Aufrufziele SootUp auf kompilierten Klassen testen. Zuordnung über Modul, binären Typnamen, JVM-Signatur und Debug-Informationen. |
| `atlas-core` | Gemeinsames Graphmodell, stabile IDs, Herkunftsnachweise, versioniertes JSON-Schema und Diagnosen. |
| `atlas-flow` | Definitionen und Verwendungen, Objektbezüge, Methodenmodelle sowie Vorwärts- und Rückwärtssuche. |
| `atlas-rules` | Versionierte Regeln für Java-Standardbibliothek, Spring, Jackson, JPA und projektspezifische Grenzen. |
| `atlas-store` | Lokaler SQLite-Index mit eingehenden und ausgehenden Kanten. Für Tests ein kleiner In-Memory-Graph. |
| `atlas-view` | Teilgraphen, Archify-Adapter, Detailansicht, Offline-Export und Browser-Tests. |
| `atlas-cli` | Scan, Abfragen, Validierung und Ausgabe mit maschinenlesbaren Fehlern. |

Im Prototyp die Zuordnung von Bytecode und Quelltext bei Lambdas, überladenen Methoden und fehlenden Zeilennummern messen. Ist sie mehrdeutig, nur die gesicherte Methodenposition anzeigen. jQAssistant als alternative Quelle für Strukturinformationen evaluieren, falls der eigene Import die benötigten Module nicht abdeckt. Keine zwei konkurrierenden Graphspeicher im MVP betreiben.

## 4. Attributanalyse im Detail

### Datenmodell

Ein Feldsymbol beschreibt die Deklaration. Jede Lese- und Schreibstelle erhält zusätzlich eine eigene Identität. So bleiben verschiedene Objektinstanzen und aufeinanderfolgende Werte unterscheidbar.

| Kategorie | Beispiele |
| --- | --- |
| Struktur | Repository, Modul, Paket, Klasse, Feld, Record-Komponente, Methode |
| Werte | Parameter, Ausdruck, lokale Definition, Feldzugriff, Argument, Rückgabewert |
| Grenzen | HTTP-Feld, Datenbankspalte, Nachrichtenfeld, Log- oder Audit-Ausgabe |
| Strukturkanten | `DECLARES`, `DEPENDS_ON`, `CALLS`, `IMPLEMENTS` |
| Wertkanten | `ASSIGN`, `READ`, `WRITE`, `ARG_TO_PARAM`, `RETURN_TO_CALL`, `TRANSFORM`, `MAP` |
| Kontext | Kontrollbedingung, möglicher Empfängertyp, Aufrufstelle, Regel-ID, Quellposition und Revisionskennung |

Nur Wertkanten dürfen einen Attributpfad verlängern. Ein Methodenaufruf allein beweist keine Wertweitergabe. Symbol-IDs aus Modul und qualifizierter Signatur ableiten. Vorkommen zusätzlich über Syntaxposition im Methodenrumpf und einen lokalen Index unterscheiden. Zeilennummern dienen der Anzeige. Für geänderte oder entfernte IDs einen ungültigen Link sichtbar kennzeichnen.

### Algorithmus

1. **Intraprozedural** · Pro Methode einen Kontrollflussgraphen aufbauen. Erreichende Definitionen mit einer Arbeitsliste bis zum Fixpunkt berechnen. Bei Verzweigungen Alternativen samt Bedingungen behalten. Überschriebene Definitionen bei eindeutiger Zuweisung entfernen.
2. **Objektbezug** · Feldzugriffe nach Feldsymbol und möglichen Erzeugungsstellen des Empfängerobjekts unterscheiden. Aliase verfolgen. Bei mehreren möglichen Objekten frühere Werte erhalten und die Mehrdeutigkeit ausweisen.
3. **Methodengrenzen** · Argumente positionsgenau mit Parametern verbinden. Pro Methode Beziehungen zwischen Eingängen, Rückgabe, Feldänderungen und externen Zielen zusammenfassen. Rückgaben nur an passende Aufrufstellen binden. Rekursive Methodengruppen gemeinsam bis zum Fixpunkt auswerten.
4. **Transformationen** · Kopie, Formatierung, Berechnung, Zusammenführung und Maskierung getrennt darstellen. Bei Verkettungen alle beitragenden Werte ausweisen. Reine Bedingungen separat einblenden. Eine Methode namens `mask` allein belegt keine wirksame Anonymisierung.
5. **Frameworks** · Im MVP explizite Spring-MVC-Request-Bindungen, Jackson-Feldnamen, JavaBeans, Records, JPA-Tabellen und Spalten sowie Spring-Data-`save` modellieren. Nur tatsächlich zugeordnete Felder übernehmen. Ein Mapping zeigt ein mögliches Persistenzziel, keinen bestätigten Datenbank-Commit.
6. **Abfragen** · Ab einer konkreten Wertstelle vorwärts oder rückwärts traversieren. Bei Auswahl einer Deklaration die einzelnen Startstellen gruppiert anbieten. Zyklen zusammenfassen, zunächst kurze Pfade zeigen und weitere auf Anforderung laden. Tiefen-, Zeit- und Pfadlimits im Ergebnis nennen.

### Aussagekraft

- **Direkt belegt** – statisch aufgelöste Anweisung mit Fundstelle.
- **Regelbasiert** – bekannte Bibliotheks- oder Framework-Semantik mit Regel-ID und Version.
- **Möglich** – mehrere Empfänger, Aliase oder Verzweigungen. Alternativen einzeln anzeigen.
- **Unaufgelöst** – fehlende Abhängigkeit, Reflection, dynamisches SQL oder unbekannter Aufruf. Hier endet der belegbare Teilpfad.

Jeder Pfad zeigt alle Einschränkungen seiner Schritte. Eine fehlende Regel erzeugt eine Diagnose. Weder gleichnamige Felder noch gemeinsame Klassenzugehörigkeit reichen als Beleg.

## 5. Bedienung und Ausgabe

Geplante Befehle für den Abnahmefall, aus dem Wurzelverzeichnis des Beispielprojekts ausgeführt.

```bash
codeatlas scan . --offline --out .atlas
codeatlas report --index .atlas --view architecture --out overview.html
codeatlas trace --index .atlas --field 'persistence:demo.CustomerEntity#email' --direction upstream --out origin.html
codeatlas trace --index .atlas --field 'api:demo.RegisterRequest#email' --direction downstream --out usage.html
codeatlas validate --index .atlas --json
```

Der Bericht öffnet sich ohne Server. Links befinden sich Modulbaum, Suche und Filter, in der Mitte der Graph, rechts die Details zum ausgewählten Schritt. Eine Pfadliste bietet dieselbe Navigation per Tastatur. Große Projekte starten mit aggregierten Modulen. Ein eigenständiger Export enthält nur die ausgewählte Sicht mit klar ausgewiesenen Grenzen. Für freie Abfragen über den Gesamtindex dient eine optionale lokale Vorschau auf der Loopback-Adresse.

Standardmäßig nur relative Pfade und Positionen exportieren. Quelltextauszüge separat aktivieren. Vor Weitergabe eine Vorschau der enthaltenen Daten anzeigen. Projektinhalte als Text behandeln, HTML-Zeichen maskieren und externe Ressourcen blockieren.

## 6. Umsetzung in abnehmbaren Etappen

Die Reihenfolge priorisiert einen funktionierenden Attributpfad vor weiteren Diagrammtypen. Zeitangaben sind grobe Planungswerte für eine erfahrene Vollzeitkraft und nach M0 zu überprüfen.

| Etappe | Aufwand | Lieferumfang und Abnahme |
| --- | --- | --- |
| M0 · Machbarkeit | 1 Woche | Maven-Testprojekt, von Hand geprüfter Sollgraph und zwei Renderer-Proben. Ein Feldzugriff lässt sich vom Bytecode zur Quelle und bis in den anklickbaren Bericht verfolgen. Entscheidung zu Renderer und Java-Frontend dokumentieren. |
| M1 · Projektkarte | 1–2 Wochen | Import, Symbolindex, Schema, CLI und Modulübersicht. Alle drei Beispielmodule sind navigierbar. Fehlende Klassen erscheinen im Scanbericht. |
| M2 · Lokaler Wertfluss | 2 Wochen | Definitionen, Verwendungen, Verzweigungen und Feldzugriffe. Überschreiben, zwei Instanzen und Aliase bestehen positive und negative Tests. |
| M3 · Methodenübergreifende Pfade | 2–3 Wochen | Aufrufkontext, Rückgabewerte, Standardbibliothek und erste Framework-Regeln. Der vollständige Abnahmefall funktioniert in beiden Richtungen. |
| M4 · Interaktives MVP | 2 Wochen | Fokus, Pfade, Inspektor, Suche, stabile Links, SVG und Offline-HTML. Browser-Tests prüfen die Navigation und den ausgeschalteten Netzwerkzugriff. |
| M5 · Große Projekte | 2–3 Wochen | Gradle-Import, inkrementeller Index, Zyklen, Rollenfilter und Detailabruf. Inkrementeller und vollständiger Scan liefern denselben fachlichen Graphen. |
| M6 · Erweiterungen | Nach Messung | MapStruct, Lombok, Streams, Collections, JDBC, Messaging, weitere Ansichten und geführte Präsentationen nach Bedarf des Pilotprojekts. |

**MVP bis M4** · 8–10 Personenwochen unter der Annahme eines vorhandenen Classpaths, verfügbarer kompilierter Klassen und des beschriebenen Framework-Umfangs. Eine vollständige Neuentwicklung des Viewers ist separat zu schätzen. M1 und M2 benötigen den Vertrag aus M0. Die Oberfläche kann ab M0 gegen den Sollgraphen entwickelt werden.

## 7. Qualität und Skalierung

| Prüfung | Freigabekriterium |
| --- | --- |
| Korrektheit | Für jeden Testfall erwartete und verbotene Kanten sowie vollständige Zielmengen im Repository hinterlegen. Alle Pflichtfälle müssen bestehen. |
| Gegenproben | Gleichnamige Felder, erneute Zuweisung, zwei Aufrufe derselben Hilfsmethode, zwei Objekte und ein nicht erreichbarer Zweig dürfen keine falschen Pfade erzeugen. |
| Unvollständigkeit | Bei Reflection, fehlendem Classpath und überschrittenem Suchlimit bleibt die letzte gesicherte Stelle sichtbar. |
| Reproduzierbarkeit | Gleiche Eingaben und Regelversionen erzeugen identisches kanonisches JSON. Laufzeiten und Zeitstempel getrennt speichern. |
| Bedienung | Direktlink, Rücksprung, Tastatur, Hell/Dunkel und reduzierte Bewegung in Browser-Tests prüfen. Ein fehlerhafter Export lässt den letzten gültigen Bericht intakt. |
| Leistung | Ab M0 Referenzhardware und Testrevision dokumentieren. Für M5 vorläufiges Ziel bei 100.000 Java-Zeilen und 20 Modulen auf 8 Kernen mit 16 GB RAM ist eine erste indizierte Pfadansicht unter 2 Sekunden im 95. Perzentil bei 100 festgelegten Abfragen mit höchstens 200 sichtbaren Knoten. Kaltstart, Speicher und Indexgröße separat messen. |

Für inkrementelle Scans Quelltext, Classpath, Compileroptionen und Regelversionen hashen. Bei geänderten Methodenzusammenfassungen abhängige Aufrufer neu berechnen. Bei unklarer Invalidierung den betroffenen Bereich vollständig scannen. An einem freigegebenen Pilotprojekt stichprobenartig reale Pfade manuell vergleichen und Fehlverbindungen sowie fehlende Verbindungen getrennt auswerten.

## 8. Erste Arbeitspakete

1. **CA-01** · Maven-Struktur und Beispielprojekt unter `fixtures/customer-flow` anlegen. Getrennte Tests für Speicherung, Audit und ein unabhängiges gleichnamiges Feld schreiben.
2. **CA-02** · `schema/graph-v1.json` und `fixtures/customer-flow/expected.json` mit Knoten, Belegstellen, erlaubten und verbotenen Pfaden definieren.
3. **CA-03** · Den Sollgraphen als Architektur- und Datenflusssicht exportieren. Archify-Version, Offline-Verhalten und Grenzen der Integration unter `docs/decisions` festhalten.
4. **CA-04** · Einen realen Setter-Aufruf analysieren, dem Feldzugriff zuordnen und gegen den Sollgraphen prüfen. Danach den ersten generierten Bericht mit dem Referenzbericht vergleichen.
5. **CA-05** · CI für Schema, Java-Tests, reproduzierbaren Export und Browser-Prüfungen einrichten. Den Offline-Test mit lokal bereitgestellten Abhängigkeiten ausführen.

CA-03 und CA-04 können nach CA-02 parallel laufen. Nach M0 anhand der Messergebnisse entscheiden, welche Bibliotheken und welcher Renderer in den ersten Release übernommen werden.

## Referenzen

- [Archify – Interaktion und Export](https://github.com/tt-a1i/archify#explore-and-share-the-output)
- [Archify – Generierung und Validierung](https://github.com/tt-a1i/archify#how-it-works)
- [Spoon](https://github.com/INRIA/spoon) und [SootUp](https://github.com/soot-oss/SootUp)
- [jQAssistant](https://github.com/jQAssistant/jqassistant), [Cytoscape.js](https://github.com/cytoscape/cytoscape.js) und [ELK.js](https://github.com/kieler/elkjs)

