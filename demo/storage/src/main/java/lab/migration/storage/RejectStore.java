package lab.migration.storage;

import org.springframework.stereotype.Service;
import lab.migration.domain.RejectedPolicy;

@Service
public class RejectStore {
    private final RejectRepository repository;
    public RejectStore(RejectRepository repository) { this.repository = repository; }

    public void record(RejectedPolicy failure) {
        Reject reject = new Reject();
        reject.setSourceLine(Integer.toString(failure.line()));
        reject.setReason(failure.reason());
        reject.setPolicyNumber(failure.policyNumber());
        repository.save(reject);
    }
}
