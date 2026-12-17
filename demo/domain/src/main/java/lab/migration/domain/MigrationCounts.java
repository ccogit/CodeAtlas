package lab.migration.domain;


public record MigrationCounts(long read, long written, long filtered, long skipped, long rollbacks) {}
