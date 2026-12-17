package lab.migration.app;

import org.junit.jupiter.api.*;
import org.springframework.boot.SpringApplication;
import org.springframework.context.ConfigurableApplicationContext;
import lab.migration.job.RunLedger;
import lab.migration.storage.*;
import lab.migration.events.LocalKafka;

class MigrationTest {
    private ConfigurableApplicationContext migrate(boolean crash) {
        return SpringApplication.run(MigrationApplication.class, "--demo.crash=" + crash,
                "--spring.datasource.url=jdbc:h2:mem:test" + crash + ";DB_CLOSE_ON_EXIT=FALSE");
    }

    @Test
    void verifyStoredValuesAndOutbox() {
        try (var ctx = migrate(false)) {
            var summary = ctx.getBean(RunLedger.class).latest();
            Assertions.assertEquals(8, summary.counts().read());
            Assertions.assertEquals(1, summary.counts().filtered());
            Assertions.assertEquals(2, summary.counts().skipped());
            Assertions.assertTrue(summary.counts().rollbacks() > 0);
            Assertions.assertEquals(5, summary.published());
            var vertraege = ctx.getBean(VertragRepository.class);
            Assertions.assertEquals(5, vertraege.count());
            var vertrag = vertraege.findById("004711").orElseThrow();
            Assertions.assertEquals("PH-00008", vertrag.getPartner().getHolderId());
            Assertions.assertEquals("MOTOR", vertrag.getProduct());
            Assertions.assertEquals("MOTOR-K1", vertrag.getPlan());
            Assertions.assertEquals("2020-01-01", vertrag.getEffectiveDate().toString());
            Assertions.assertNull(vertrag.getExpiryDate());
            Assertions.assertEquals("ACTIVE", vertrag.getStatus());
            Assertions.assertEquals("123.45", vertrag.getBeitrag().getInstallment().toPlainString());
            Assertions.assertEquals(12, vertrag.getBeitrag().getPaymentsPerYear());
            Assertions.assertEquals("EUR", vertrag.getBeitrag().getCurrency());
            Assertions.assertEquals("AG-000007", vertrag.getPartner().getBrokerId());
            Assertions.assertEquals(3L, vertrag.getVorgang().getRevision());
            Assertions.assertEquals("1481.40", vertrag.getBeitrag().getAnnualPremium().toPlainString());
            Assertions.assertFalse(vertrag.getVorgang().getReviewRequired());
            Assertions.assertTrue(vertraege.findById("004714").orElseThrow().getVorgang().getReviewRequired());
            var jdbc = ctx.getBean(org.springframework.jdbc.core.JdbcTemplate.class);
            var rows = java.util.Map.of("vertrag", 5, "vorgang", 5, "partner", 5, "beitrag", 5,
                    "risiko", 6, "deckung", 8, "selbstbeteiligung", 8);
            rows.forEach((table, count) -> Assertions.assertEquals(count,
                    jdbc.queryForObject("select count(*) from " + table, Integer.class), table));
            Assertions.assertEquals(2, vertrag.getRisiken().size());
            Assertions.assertEquals("20095", vertrag.getRisiken().get(1).getPostalCode());
            var first = vertrag.getRisiken().get(0);
            Assertions.assertEquals(1L, first.getRiskNumber());
            Assertions.assertEquals("01234", first.getPostalCode());
            Assertions.assertEquals("DE", first.getCountry());
            Assertions.assertEquals(java.util.List.of("FULL", "LIABILITY"),
                    first.getDeckungen().stream().map(Deckung::getCoverageType).toList());
            var liability = first.getDeckungen().get(1);
            Assertions.assertEquals("50000.00", liability.getInsuredSum().toPlainString());
            Assertions.assertEquals("150.00", liability.getSelbstbeteiligung().getDeductible().toPlainString());
            Assertions.assertTrue(vertraege.findById("004716").isEmpty());
            Assertions.assertEquals("004711|3|ACTIVE|1481.40", ctx.getBean(OutboxRepository.class)
                    .findById("004711:3").orElseThrow().getPayload());
            var rejected = ctx.getBean(RejectRepository.class);
            Assertions.assertEquals("INVALID_DATE", rejected.findById("29").orElseThrow().getReason());
            Assertions.assertEquals("UNKNOWN_PRODUCT", rejected.findById("43").orElseThrow().getReason());
        }
    }

    @Test
    void restartDoesNotDuplicateRows() {
        try (var ctx = migrate(true)) {
            var result = ctx.getBean(RunLedger.class).latest();
            Assertions.assertEquals(5, result.policies());
            Assertions.assertEquals(2, result.rejects());
            Assertions.assertEquals(5, result.published());
            Assertions.assertEquals(5, ctx.getBean(LocalKafka.class).delivered());
            Assertions.assertEquals(2, ctx.getBean(org.springframework.jdbc.core.JdbcTemplate.class)
                    .queryForObject("select count(*) from BATCH_JOB_EXECUTION", Integer.class));
            Assertions.assertEquals(1, ctx.getBean(org.springframework.jdbc.core.JdbcTemplate.class)
                    .queryForObject("select count(*) from BATCH_JOB_INSTANCE", Integer.class));
        }
    }
}
