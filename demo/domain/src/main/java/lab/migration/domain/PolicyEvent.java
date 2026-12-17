package lab.migration.domain;


public record PolicyEvent(String policyNumber, long revision, String status, String annualPremium) {}
