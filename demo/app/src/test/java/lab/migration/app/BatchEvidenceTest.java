package lab.migration.app;

import codeatlas.batch.CommitTrace;
import lab.migration.domain.*;
import lab.migration.host.*;
import lab.migration.processing.MappedPolicy;
import lab.migration.rules.CoverageTypeRule;
import org.junit.jupiter.api.Test;
import org.springframework.boot.SpringApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.PlatformTransactionManager;
import java.nio.file.*;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;

class BatchEvidenceTest {
    static final class Config {
        final List<CommitTrace.Observation> rows=new ArrayList<>();

        private final Map<HostDeckung,HostRecord> raw=new IdentityHashMap<>();

        @Bean HostContractReader.DecodeObserver observeDecoder() {
            return (records,item)->{
                var lines=records.stream().filter(r->r.type().equals("DECKUNG")).iterator();
                for(var risk:item.policy().risiken()) for(var cover:risk.deckungen()) {
                    var record=lines.next();
                    assertEquals(cover.coverageCode(),record.fields().get(0));
                    assertEquals(cover.sumCents(),record.fields().get(1));
                    raw.put(cover,record);
                }
                assertFalse(lines.hasNext());
            };
        }

        @Bean CommitTrace<HostLine,MappedPolicy> trace(JdbcTemplate db, PlatformTransactionManager tx) {
            return new CommitTrace<>(db,tx,this::bind,rows::add);
        }

        List<CommitTrace.Probe> bind(HostLine row, MappedPolicy item) {
            var checks=new ArrayList<CommitTrace.Probe>();
            var policy=item.vertrag();
            for (var risk:row.policy().risiken()) for (var source:risk.deckungen()) {
                long number=Long.parseLong(risk.riskNo());
                String type=CoverageTypeRule.apply(source.coverageCode());
                var targets=policy.getRisiken().stream().filter(r->r.getRiskNumber()==number)
                    .flatMap(r->r.getDeckungen().stream()).filter(d->type.equals(d.getCoverageType())).toList();
                assertEquals(1,targets.size());
                HostRecord record=Objects.requireNonNull(raw.get(source));
                String key=policy.getPolicyNumber()+"/"+number+"/"+type;
                String from=" from deckung d join risiko r on r.id=d.risiko_id "+
                    "where r.policy_number=? and r.risk_number=? and d.coverage_type=?";
                var columns=HostLayout.columns(record.type());
                checks.add(new CommitTrace.Probe(columns.get(0)+" · Zeile "+record.line(),
                    "lab.migration.domain.HostDeckung#coverageCode","lab.migration.storage.Deckung#coverageType",
                    "deckung.coverage_type",key,record.fields().get(0),targets.getFirst().getCoverageType(),
                    "select d.coverage_type"+from,policy.getPolicyNumber(),number,type));
                checks.add(new CommitTrace.Probe(columns.get(1)+" · Zeile "+record.line(),"lab.migration.domain.HostDeckung#sumCents",
                    "lab.migration.storage.Deckung#insuredSum","deckung.insured_sum",
                    key,record.fields().get(1),targets.getFirst().getInsuredSum(),
                    "select d.insured_sum"+from,
                    policy.getPolicyNumber(),number,type));
            }
            return checks;
        }
    }

    @Test void independentInventorySchemaAndRollback() {
        var ds=new org.springframework.jdbc.datasource.DriverManagerDataSource("jdbc:h2:mem:stock;DB_CLOSE_DELAY=-1");
        var db=new JdbcTemplate(ds);
        db.execute("create table stock(sku int, qty int)");
        db.update("insert into stock values (2,7),(3,2),(4,1),(4,2)");
        var tx=new org.springframework.jdbc.support.JdbcTransactionManager(ds);
        var results=new ArrayList<CommitTrace.Observation>();
        record Stock(int sku,int qty) {}
        var trace=new CommitTrace<String,Stock>(db,tx,(input,item)->List.of(
                new CommitTrace.Probe("feed[2]","warehouse.Input#amount","warehouse.Stock#qty","stock.qty",
                    String.valueOf(item.sku()),input,item.qty(),"select qty from stock where sku=?",item.sku())),results::add);
        var job=new org.springframework.batch.core.JobExecution(
                new org.springframework.batch.core.JobInstance(7L,"inventory"),new org.springframework.batch.core.JobParameters());
        var step=new org.springframework.batch.core.StepExecution("loadStock",job,8L);
        org.springframework.batch.core.scope.context.StepSynchronizationManager.register(step);
        try {
            for(boolean rollback:new boolean[]{true,false}){
                new org.springframework.transaction.support.TransactionTemplate(tx).executeWithoutResult(status->{
                    var chunk=new org.springframework.batch.item.Chunk<Stock>();
                    for(int i=1;i<=5;i++){
                        var item=new Stock(i,7);
                        trace.processed("007",item);
                        chunk.add(item);
                    }
                    trace.before(chunk);
                    db.update("insert into stock values (1,7)");
                    trace.written(chunk);
                    assertTrue(results.isEmpty());
                    if(rollback)status.setRollbackOnly();
                });
                if(rollback)assertTrue(results.isEmpty());
            }
            assertEquals(List.of("INSERTED","PRESENT","MISMATCH","AMBIGUOUS","MISSING"),
                results.stream().map(CommitTrace.Observation::status).toList());
        } finally {
            org.springframework.batch.core.scope.context.StepSynchronizationManager.close();
        }
    }

    @Test void committed() throws Exception {
        try(var app=new SpringApplication(MigrationApplication.class,Config.class).run(
                "--spring.datasource.url=jdbc:h2:mem:trace;DB_CLOSE_ON_EXIT=FALSE")) {
            var rows=app.getBean(Config.class).rows;
            assertEquals(16,rows.size());
            assertEquals(8,rows.stream().map(CommitTrace.Observation::key).distinct().count());
            assertTrue(rows.stream().allMatch(r->r.status().equals("INSERTED")),rows.toString());
            assertTrue(rows.stream().anyMatch(r->r.input().equals("2500000") && r.stored().equals("25000.00")));
            Files.createDirectories(Path.of("../target"));
            new com.fasterxml.jackson.databind.ObjectMapper().writerWithDefaultPrettyPrinter()
                .writeValue(Path.of("../target/codeatlas-commits.json").toFile(),rows);
        }
    }
}
