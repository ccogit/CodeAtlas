package lab.migration.domain;


public record RejectedPolicy(int line, String policyNumber, String reason) {}
