package lab.migration.host;

import java.util.List;

/** Eine Zeile der Host-Datei: Satzart und ihre Felder. */
public record HostRecord(int line, String type, List<String> fields) {}
