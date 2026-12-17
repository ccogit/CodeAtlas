package lab.migration.domain;


public record HostPolicy(String contractNo,
        String customerNo,
        String lineCode,
        String tariffCode,
        String startYmd,
        String endYmd,
        String stateCode,
        String premiumCents,
        String frequencyCode,
        String currencyCode,
        String sumCents,
        String excessCents,
        String postal,
        String countryCode,
        String agentNo,
        String revisionNo) {}
