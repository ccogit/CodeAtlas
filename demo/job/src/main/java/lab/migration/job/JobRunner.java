package lab.migration.job;

import lab.migration.storage.*;
import lab.migration.domain.RunSummary;
import org.springframework.batch.core.*;
import org.springframework.batch.core.launch.JobLauncher;
import org.springframework.stereotype.Component;
import java.util.ArrayList;

@Component
public class JobRunner {
    private final JobLauncher launcher;
    private final Job job;
    private final PolicyRepository policies;
    private final RejectRepository rejects;
    private final OutboxRepository outbox;
    private final RunLedger ledger;
    public JobRunner(JobLauncher launcher, Job job, PolicyRepository policies, RejectRepository rejects,
                     OutboxRepository outbox, RunLedger ledger) {
        this.launcher = launcher;
        this.job = job;
        this.policies = policies;
        this.rejects = rejects;
        this.outbox = outbox;
        this.ledger = ledger;
    }

    public RunSummary migrate(String input, boolean restart) throws Exception {
        JobParameters params = new JobParametersBuilder().addString("input", input).toJobParameters();
        var attempts = new ArrayList<JobExecution>();
        JobExecution first = launcher.run(job, params);
        attempts.add(first);
        if (restart && first.getStatus() == BatchStatus.FAILED) {
            System.out.println("Restart jobInstance=" + first.getJobInstance().getInstanceId()
                    + " committed=" + policies.count());
            attempts.add(launcher.run(job, params));
        }
        var last = attempts.getLast();
        if (last.getStatus() != BatchStatus.COMPLETED)
            throw new IllegalStateException("Migration failed", last.getAllFailureExceptions().getFirst());
        var result = new RunSummary(last.getStatus().name(), new StepTotals().sum(attempts),
                policies.count(), rejects.count(), outbox.countBySentTrue());
        ledger.finish(result);
        return result;
    }
}
