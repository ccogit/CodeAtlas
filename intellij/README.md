# CodeAtlas für IntelliJ IDEA · 0.3.0

Das Plugin liest den Projektindex und die Java-PSI von IntelliJ. Es verwendet den SVG-Viewer der CLI. Es führt weder den analysierten Code noch den Build des geöffneten Projekts aus. Die Analyse arbeitet lokal ohne Python, KI und externen Dienst.

Der [Spring-Batch-Demofall](../demo/README.md) enthält 15 Aufgaben zur Vertragsmigration. Für die erste Suche im Editor bei `Beitrag.annualPremium` starten. Version 0.3.0 berücksichtigt ausgewählte Dezimal-, Datums- und Zahlenoperationen aus [conversions.txt](../conversions.txt) sowie den Schlüssel und mögliche Ergebnisse einfacher switch-Ausdrücke.

## Installation

[CodeAtlas-0.3.0.zip herunterladen](https://github.com/ccogit/CodeAtlas/raw/refs/heads/main/intellij/dist/CodeAtlas-0.3.0.zip)

SHA-256 `cb6ec047dabb7c3ee94d545523fc21799eb13ecd95e2b28ba66297673ac50505`

1. In IntelliJ IDEA **Settings → Plugins → Zahnrad → Install Plugin from Disk…** aufrufen.
2. Das unveränderte ZIP aus dem Build auswählen. Den Neustart bestätigen, falls IDEA dazu auffordert.
3. Ein Java-Projekt öffnen, die Indizierung abwarten und **View → Tool Windows → CodeAtlas** wählen.

Das Build wurde mit IntelliJ IDEA Community 2024.3.5, Build 243.26053.27, erstellt. Voraussetzung ist das aktive Java-Plugin. Für neuere IDE-Versionen ist die Kompatibilität separat zu prüfen.

## Arbeiten im Projekt

| Auswahl im Kontextmenü CodeAtlas | Ergebnis |
| --- | --- |
| Java-Feld oder Record-Komponente → Trace Attribute | Alle modellierten Zugriffe und die damit verbundenen Wertpfade |
| Methode → Show Call Graph | Aufrufer und aufgerufene Methoden im Projekt |
| Klasse → Show Dependencies | Typabhängigkeiten und Querverweise |
| Modul im Projektbaum → Analyze Architecture | Abhängigkeiten des Moduls. Der Knopf Architektur zeigt das ganze Projekt. |

**Beispiel** · Im Verzeichnis [customer-flow](../fixtures/customer-flow) die pom.xml als Maven-Projekt öffnen. Im Editor den Cursor auf die Deklaration von `CustomerEntity.email` stellen. **Trace Attribute → Herkunft** führt über Setter und Normalisierung zur Eingabe. Bei der Record-Komponente `RegisterRequest.email` zeigt **Verwendung** die Zweige zur Spalte und zum Audit. Ein Klick auf einen Knoten öffnet die Quellposition im Editor. Über **Pfad wählen** ein direktes Ziel festlegen.

Das Toolfenster aktualisiert die zuletzt angeforderte Analyse nach einer Bearbeitung von Java-Dokumenten mit etwa 900 ms Verzögerung. Bei verborgenem Fenster erfolgt der Scan beim nächsten Einblenden. Bei großen Projekten **Automatisch** ausschalten und **Aktualisieren** verwenden. Nach Änderungen an Projektstruktur, SDK oder externen Dateien manuell aktualisieren. Die eingezoomte Ansicht wird bei einem Rescan zurückgesetzt.

## Grenzen

- Der interaktive Viewer benötigt JCEF. Ohne JCEF steht eine Liste mit Quellnavigation per Doppelklick zur Verfügung. Die Webansicht und die IDE-Kommunikation sind getrennte Komponenten. Der Klick übermittelt eine Knoten-ID, die nur gegen die aktuelle Ergebnismenge aufgelöst wird.
- Architektur, Klassen und Methoden verwenden einen Strukturgraphen. Erst **Trace Attribute** berechnet zusätzlich Wertflüsse. In der reinen Strukturansicht können Deklarationen ohne berechnete Wertpfade erscheinen.
- Die PSI-Analyse und der Compiler-Scanner der CLI sind eigenständige Implementierungen. Ergebnisse können voneinander abweichen. Unterstützt sind unter anderem Parameter, lokale Variablen, einfache Aliase, Aufrufe, Setter, Rückgaben, Records und ausgewählte String-Operationen.
- RequestBody, JsonProperty, Table, Column, Repository.save und Audit.write sind Konventionen. Modellierte Ziele belegen keine tatsächliche Laufzeitausführung. Dynamische Bindung, Reflection, nicht aufgelöste Bibliotheken, Collection-Flüsse, Schleifen und bedingte Seiteneffekte können zu falschen oder fehlenden Verbindungen führen. Unabhängige Einstiegspunkte teilen keinen Objektzustand.
- Die Analyse begrenzt die Strukturaufnahme bei 60.000 Knoten zwischen Dateien, die Wertanalyse bei etwa 85.000 Knoten sowie pro Einstieg auf 14 Aufrufebenen und 300 Methodenbesuche. Der Viewer zeigt bis zu 180 Knoten gleichzeitig. Bei gekürzten Ergebnissen und offenen Grenzen die Hinweise prüfen. Analyse und Aktualisierung sind vollständige Scans des Projektindex.

## Lokal bauen und testen

Erforderlich sind JDK 21, Gradle 8.13 und eine lokale IDEA-Installation 2024.3.5 mit gebündeltem Kotlin-Compiler. IDEA_HOME muss auf das Installationsverzeichnis mit lib und plugins zeigen, unter macOS auf den Unterordner Contents. Alternativ `-PideaHome=/pfad/zur/IDE` übergeben.

```bash
cd intellij
export IDEA_HOME=/pfad/zur/IDE
gradle --offline buildPlugin
```

Das installierbare Archiv liegt unter `build/distributions/CodeAtlas-0.3.0.zip`. Nur das Plugin und der gemeinsame Viewer werden eingepackt.

```bash
gradle testPlugin
```

Der lokale Test verwendet IntelliJs Testframework und prüft Datenflüsse, Quellpositionen, Abhängigkeiten und Fokus in allen vier Ansichten. Für die zusätzlichen Testbibliotheken verwendet Gradle Maven Central. Für den Offline-Test ein Verzeichnis mit JUnit 4.13.2, Hamcrest Core 1.3 und opentest4j 1.3.0 über `--offline -PtestJars=/pfad/zu/jars` angeben. Der Test läuft ohne sichtbares IDE-Fenster.
