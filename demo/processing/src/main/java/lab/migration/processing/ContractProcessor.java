package lab.migration.processing;

import lab.migration.rules.ArchiveFilter;
import lab.migration.domain.*;
import org.springframework.batch.item.ItemProcessor;
import org.springframework.stereotype.Component;

@Component
public class ContractProcessor implements ItemProcessor<HostLine, MappedPolicy> {
    private final ArchiveFilter filter = new ArchiveFilter();
    private final FailurePlan failures;
    private final PolicyPipeline pipeline;
    public ContractProcessor(FailurePlan failures, PolicyPipeline pipeline) {
        this.failures = failures;
        this.pipeline = pipeline;
    }
    public MappedPolicy process(HostLine row) {
        if (filter.archived(row.policy())) return null;
        failures.before(row);
        return pipeline.transform(row.policy());
    }
}
