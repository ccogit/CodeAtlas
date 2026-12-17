package lab.migration.api;

import lab.migration.job.RunLedger;
import lab.migration.domain.RunSummary;
import lab.migration.storage.*;
import org.springframework.web.bind.annotation.*;

@RestController
public class RunController {
    private final RunLedger ledger;
    private final RejectRepository rejects;
    public RunController(RunLedger ledger, RejectRepository rejects) {
        this.ledger = ledger;
        this.rejects = rejects;
    }
    @GetMapping("/run")
    public RunSummary status() { return ledger.latest(); }
    @GetMapping("/rejects")
    public java.util.List<Reject> rejected() { return rejects.findAll(); }
}
