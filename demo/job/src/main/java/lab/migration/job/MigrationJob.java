package lab.migration.job;

import lab.migration.domain.*;
import lab.migration.host.*;
import lab.migration.processing.*;
import org.springframework.batch.core.*;
import org.springframework.batch.core.configuration.annotation.StepScope;
import org.springframework.batch.core.job.builder.JobBuilder;
import org.springframework.batch.core.repository.JobRepository;
import org.springframework.batch.core.step.builder.StepBuilder;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.*;
import org.springframework.transaction.PlatformTransactionManager;

@Configuration
public class MigrationJob {
    @Bean
    @StepScope
    HostContractReader hostReader(@Value("#{jobParameters['input']}") String input,
            org.springframework.beans.factory.ObjectProvider<HostContractReader.DecodeObserver> observer) {
        var reader=new HostReaderFactory().create(input);
        observer.ifAvailable(reader::observe);
        return reader;
    }

    @Bean
    Step importPolicies(JobRepository repo, PlatformTransactionManager tx,
                        org.springframework.beans.factory.ObjectProvider<codeatlas.batch.CommitTrace<HostLine,MappedPolicy>> trace,
                        HostContractReader reader, ContractProcessor processor,
                        PolicyWriter writer, SkipAudit skipAudit,
                        @Value("${demo.chunk:2}") int chunk) {
        var step = new StepBuilder("importPolicies", repo)
                .<HostLine, MappedPolicy>chunk(chunk, tx)
                .reader(reader).processor(processor).writer(writer)
                .faultTolerant().retry(TemporaryHostFailure.class).retryLimit(3)
                .skip(BadRecord.class).skipLimit(100)
                .listener(skipAudit);
        trace.ifAvailable(observer -> step.listener((Object)observer));
        return step.build();
    }

    @Bean
    Step publishEvents(JobRepository repo, PlatformTransactionManager tx, PublishTask publish) {
        return new StepBuilder("publishEvents", repo).tasklet(publish, tx).build();
    }

    @Bean
    Job migrateContracts(JobRepository repo, Step importPolicies, Step publishEvents) {
        return new JobBuilder("migrateContracts", repo).start(importPolicies).next(publishEvents).build();
    }
}
