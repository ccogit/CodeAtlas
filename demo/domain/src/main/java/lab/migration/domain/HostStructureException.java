package lab.migration.domain;

/** Die Satzfolge der Host-Datei ist ungültig. Stoppt den Job und wird nicht übersprungen. */
public final class HostStructureException extends MigrationException {
    public HostStructureException(int line, String message) { super("HOST_STRUCTURE line " + line + ": " + message); }
}
