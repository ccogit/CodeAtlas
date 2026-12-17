package lab.migration.domain;


public record RunSummary(String status, MigrationCounts counts, long policies, long rejects, long published) {}
