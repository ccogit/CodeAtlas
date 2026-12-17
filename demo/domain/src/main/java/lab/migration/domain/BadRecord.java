package lab.migration.domain;


public final class BadRecord extends MigrationException {
    public BadRecord(String message) { super(message); }
}
