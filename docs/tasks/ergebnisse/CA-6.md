# CA-6: Graph direkt im Plugin-Fenster oder Browser zeigen

- Ursache: IDEA 2026.3 liefert JCEF als eigenes Plugin aus. Ohne deklarierte Abhängigkeit endete das Toolfenster mit `NoClassDefFoundError: JBCefApp`.
- `plugin.xml` bindet `com.intellij.modules.jcef` optional ein. `EmbeddedViewer` kapselt alle JCEF-Zugriffe.
- Knopf **Im Browser öffnen** ohne Speicherdialog, automatisch bei fehlendem JCEF. CLI: `--open`.
- Beleg: isolierte Headless-Instanz von IDEA 263.8311.190. Ohne Abhängigkeit tritt der Fehler auf, mit Abhängigkeit rendert der Viewer 9 Knoten und meldet über die Editor-Brücke zurück.
- `gradle testPlugin` läuft unter Windows mit IDEA 2026.3: 2 Tests grün, darunter der Feldvergleich 20 von 20 über die PSI-Analyse.
- Der Quellstand der verteilten Versionen 0.3.1 und 0.3.2 lag nicht im Repository. Die Fehlerbehandlung beim Start des Viewers ist sinngemäß übernommen, der Knopf „HTML speichern“ durch **Im Browser öffnen** ersetzt.
- Nicht geprüft: Bedienung im sichtbaren Toolfenster und der Klick auf **Im Browser öffnen**.
