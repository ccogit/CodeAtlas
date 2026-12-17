package lab.migration.processing;

import org.springframework.stereotype.Component;
import org.springframework.beans.factory.annotation.Value;
import java.util.concurrent.atomic.AtomicBoolean;
import lab.migration.domain.*;

@Component
public class FailurePlan {
    private final AtomicBoolean retry = new AtomicBoolean();
    private final AtomicBoolean crash = new AtomicBoolean();
    private final boolean interrupt;
    public FailurePlan(@Value("${demo.crash:false}") boolean interrupt) { this.interrupt = interrupt; }

    public void before(HostLine row) {
        if (!"00-4717".equals(row.policy().vertrag().contractNo())) return;
        if (retry.compareAndSet(false, true)) throw new TemporaryHostFailure("RETRY_ONCE");
        if (interrupt && crash.compareAndSet(false, true)) throw new SimulatedCrash("RESTART_DEMO");
    }
}
