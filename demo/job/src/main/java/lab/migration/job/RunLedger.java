package lab.migration.job;

import org.springframework.stereotype.Component;
import lab.migration.domain.RunSummary;

@Component
public class RunLedger {
    private volatile RunSummary latest;
    public void finish(RunSummary result) { latest = result; }
    public RunSummary latest() { return latest; }
}
