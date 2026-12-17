package lab.migration.domain;


public final class SimulatedCrash extends MigrationException {
    public SimulatedCrash(String message) { super(message); }
}
