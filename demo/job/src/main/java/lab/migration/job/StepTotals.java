package lab.migration.job;

import lab.migration.domain.MigrationCounts;
import java.util.List;
import org.springframework.batch.core.*;

public class StepTotals {
    public MigrationCounts sum(List<JobExecution> attempts) {
        long read=0, written=0, filtered=0, skipped=0, rollbacks=0;
        for (JobExecution execution : attempts) {
            for (StepExecution step : execution.getStepExecutions()) {
                if (!"importPolicies".equals(step.getStepName())) continue;
                read += step.getReadCount();
                written += step.getWriteCount();
                filtered += step.getFilterCount();
                skipped += step.getSkipCount();
                rollbacks += step.getRollbackCount();
            }
        }
        return new MigrationCounts(read, written, filtered, skipped, rollbacks);
    }
}
