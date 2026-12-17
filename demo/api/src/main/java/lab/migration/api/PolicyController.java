package lab.migration.api;

import lab.migration.storage.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.http.ResponseEntity;

@RestController
@RequestMapping("/policies")
public class PolicyController {
    private final PolicyRepository policies;
    public PolicyController(PolicyRepository policies) { this.policies = policies; }
    @GetMapping("/{number}")
    public ResponseEntity<Policy> policy(@PathVariable String number) {
        return ResponseEntity.of(policies.findById(number));
    }
}
