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
            var policies = ctx.getBean(PolicyRepository.class);
            Assertions.assertEquals(5, policies.count());
            var p = policies.findById("004711").orElseThrow();
            Assertions.assertEquals("PH-00008", p.getHolderId());
            Assertions.assertEquals("MOTOR", p.getProduct());
            Assertions.assertEquals("MOTOR-K1", p.getPlan());
            Assertions.assertEquals("2020-01-01", p.getEffectiveDate().toString());
            Assertions.assertNull(p.getExpiryDate());
            Assertions.assertEquals("ACTIVE", p.getStatus());
            Assertions.assertEquals("123.45", p.getInstallment().toPlainString());
            Assertions.assertEquals(12, p.getPaymentsPerYear());
            Assertions.assertEquals("EUR", p.getCurrency());
            Assertions.assertEquals("50000.00", p.getInsuredSum().toPlainString());
            Assertions.assertEquals("150.00", p.getDeductible().toPlainString());
            Assertions.assertEquals("01234", p.getPostalCode());
            Assertions.assertEquals("DE", p.getCountry());
            Assertions.assertEquals("AG-000007", p.getBrokerId());
            Assertions.assertEquals(3L, p.getRevision());
            Assertions.assertEquals("1481.40", p.getAnnualPremium().toPlainString());
            Assertions.assertFalse(p.getReviewRequired());
            Assertions.assertTrue(policies.findById("004714").orElseThrow().getReviewRequired());
            Assertions.assertTrue(policies.findById("004716").isEmpty());
            Assertions.assertEquals("004711|3|ACTIVE|1481.40", ctx.getBean(OutboxRepository.class)
                    .findById("004711:3").orElseThrow().getPayload());
            var rejected = ctx.getBean(RejectRepository.class);
            Assertions.assertEquals("INVALID_DATE", rejected.findById("4").orElseThrow().getReason());
            Assertions.assertEquals("UNKNOWN_PRODUCT", rejected.findById("6").orElseThrow().getReason());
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
