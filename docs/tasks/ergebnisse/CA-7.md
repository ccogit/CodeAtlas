# CA-7 · Migrationsspezifikation

CA-8 integriert die vier beauftragten Bereiche in Plugin 0.7.0. Die Grundlage bilden die vorangegangenen, bislang lokalen Änderungen an Attributfluss und Spring-Batch-Belegen. Die Installation und die fachlichen Grenzen stehen in [der Anleitung](../../migrationsspezifikation.md).

Die Koordination und PSI-Integration liefen mit Codex im Sitzungsmodell, die Mapping-Analyse mit GPT-6.2-Sol medium und der Export mit GPT-6.1-Sol medium. Die Aira-Zeitmessung hat beim Start das voreingestellte Profil claude-opus gemeldet. Die tatsächliche Umsetzung erfolgte durch Codex.

Drei IntelliJ-Tests bestanden. Der lokale Chromium-Test tests/migration.py prüfte Objektzugriff, CoverageTypeRule, Decoder-Leseausdruck, H2-Belege, Bearbeitung, Wiederladen, Vergleichsstand und beide Exportformate. Die Dateien entstehen unter test-output. Die Laufdaten stammen aus dem zuvor geprüften BatchEvidenceTest. Das native JCEF-Fenster und die Darstellung in Desktop-Excel wurden nicht interaktiv geprüft.
