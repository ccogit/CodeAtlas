# CodeAtlas für IntelliJ IDEA · 0.7.0

Das Plugin liest den Projektindex und die Java-PSI von IntelliJ. Es verwendet den SVG-Viewer der CLI. Es führt weder den analysierten Code noch den Build des geöffneten Projekts aus. Die Analyse arbeitet lokal ohne Python, KI und externen Dienst.

Der [Spring-Batch-Demofall](../demo/README.md) enthält 16 Aufgaben zur Vertragsmigration. Für die erste Suche im Editor bei `Beitrag.annualPremium` starten. Das Plugin berücksichtigt ausgewählte Dezimal-, Datums- und Zahlenoperationen aus [conversions.txt](../conversions.txt) sowie den Schlüssel und mögliche Ergebnisse einfacher switch-Ausdrücke.

## Migration

**Migration** im Toolfenster startet die projektweite [Migrationsspezifikation](../docs/migrationsspezifikation.md). Die Ansicht kombiniert Objektaufbau, Lesezugriffe, Mapping, Regeln, Qualität und Export.

## Trace Attribute

Bei mehreren Zugriffen startet die Ansicht mit einem Zugriff, der möglichst sowohl Eingänge als auch Ausgänge hat. Die Seitenleiste erschließt weitere Zugriffe und bekannte Empfängerobjekte. Bis zu 32 Knoten um den Fokus sind sichtbar. Für längere Verläufe einen Randknoten anklicken. Ein offener Aufruf belegt keine Speicherung.

ELK.js 0.10.0 ist für das Layout lokal enthalten ([Quellcode](https://github.com/kieler/elkjs/tree/v0.10.0), [EPL 2.0](src/main/resources/elk/LICENSE.md)).

## Spring Batch und Datenbank

[Einrichtung und Aussagekraft](../docs/batch-trace.md) · Über dem Java-Pfad stehen Decoder, Reader, Processor, Writer und Spalte. Die Auswahl wechselt den Datensatz. Ein grüner Beleg kennzeichnet einen vor dem Schreiben fehlenden, nach dem Commit eindeutig gelesenen und wertgleichen Datensatz.

## Installation

[CodeAtlas-0.7.0.zip herunterladen](dist/CodeAtlas-0.7.0.zip)

SHA-256 `3f5c4f7329b6d9bfe258018d19c0a7280b7104b5e2acfbd861310a31beb15723`

1. In IntelliJ IDEA **Settings → Plugins → Zahnrad → Install Plugin from Disk…** aufrufen.
2. Das unveränderte ZIP aus dem Build auswählen. Den Neustart bestätigen, falls IDEA dazu auffordert.
3. Ein Java-Projekt öffnen, die Indizierung abwarten und **View → Tool Windows → CodeAtlas** wählen.

Version 0.7.0 benötigt IntelliJ IDEA 2026.3 oder neuer und das aktive Java-Plugin. Gebaut und getestet wurde sie mit Build 263.8311.190. Für IDEA 2024.3 gibt es weiterhin [Version 0.3.0](dist/CodeAtlas-0.3.0.zip).

## Graph ansehen

Jede Auswahl im Kontextmenü zeigt den Graphen direkt im Toolfenster **CodeAtlas**. Ein Klick auf einen Knoten öffnet die Quellstelle im Editor. **Im Browser öffnen** zeigt denselben Graphen mit einem Klick im Standardbrowser, zum Beispiel auf einem zweiten Bildschirm. Es muss keine Datei gespeichert werden. Das Plugin legt dafür eine Seite je Projekt im Cache der IDE ab und überschreibt sie beim nächsten Öffnen. Im externen Browser gibt es keine Sprünge in den Editor.

Das Toolfenster nutzt das mitgelieferte IDE-Plugin **Web Browser (JCEF)**. Ist es deaktiviert, öffnet jede Auswahl den Graphen automatisch im Browser.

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

- Der interaktive Viewer benötigt JCEF. Ohne JCEF öffnet sich der Graph im Browser, und das Toolfenster zeigt eine Liste mit Quellnavigation per Doppelklick. Die Webansicht und die IDE-Kommunikation sind getrennte Komponenten. Der Klick übermittelt eine Knoten-ID, die nur gegen die aktuelle Ergebnismenge aufgelöst wird.
- Architektur, Klassen und Methoden verwenden einen Strukturgraphen. Erst **Trace Attribute** berechnet zusätzlich Wertflüsse. In der reinen Strukturansicht können Deklarationen ohne berechnete Wertpfade erscheinen.
- Die PSI-Analyse und der Compiler-Scanner der CLI sind eigenständige Implementierungen. Ergebnisse können voneinander abweichen. Unterstützt sind unter anderem Parameter, lokale Variablen, einfache Aliase, Aufrufe, Setter, Rückgaben, Records und ausgewählte String-Operationen.
- RequestBody, JsonProperty, Table, Column, Repository.save und Audit.write sind Konventionen. Modellierte Ziele belegen keine tatsächliche Laufzeitausführung. Dynamische Bindung, Reflection, nicht aufgelöste Bibliotheken, Collection-Flüsse, Schleifen und bedingte Seiteneffekte können zu falschen oder fehlenden Verbindungen führen. Unabhängige Einstiegspunkte teilen keinen Objektzustand.
- Die Analyse begrenzt die Strukturaufnahme bei 60.000 Knoten zwischen Dateien, die Wertanalyse bei etwa 85.000 Knoten sowie pro Einstieg auf 14 Aufrufebenen und 300 Methodenbesuche. Der Viewer zeigt bis zu 180 Knoten gleichzeitig. Bei gekürzten Ergebnissen und offenen Grenzen die Hinweise prüfen. Analyse und Aktualisierung sind vollständige Scans des Projektindex.

## Lokal bauen und testen

Erforderlich sind JDK 21 oder neuer, Gradle und eine lokale IDEA-Installation 2026.3 mit gebündeltem Kotlin-Compiler. Getestet wurde mit Gradle 9.9.3 unter Windows. IDEA_HOME muss auf das Installationsverzeichnis mit lib und plugins zeigen, unter macOS auf den Unterordner Contents. Alternativ `-PideaHome=/pfad/zur/IDE` übergeben.

```bash
cd intellij
export IDEA_HOME=/pfad/zur/IDE
gradle --offline buildPlugin
```

Das installierbare Archiv liegt unter `build/distributions/CodeAtlas-0.7.0.zip`. Nur das Plugin und der gemeinsame Viewer werden eingepackt.

```bash
gradle testPlugin
```

Der lokale Test verwendet IntelliJs Testframework und prüft Datenflüsse, Quellpositionen, Abhängigkeiten und Fokus in allen vier Ansichten. Gradle lädt die Testbibliotheken aus Maven Central und das zur IDE passende Testframework aus dem IntelliJ-Repository von JetBrains. Für den Offline-Test ein Verzeichnis mit allen unter `fixture` in [build.gradle](build.gradle) genannten Bibliotheken über `--offline -PtestJars=/pfad/zu/jars` angeben. Der Test läuft ohne sichtbares IDE-Fenster.
