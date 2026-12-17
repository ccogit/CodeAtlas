package lab.migration.api;

import lab.migration.storage.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.http.ResponseEntity;

@RestController
@RequestMapping("/policies")
public class PolicyController {
    private final VertragRepository vertraege;
    public PolicyController(VertragRepository vertraege) { this.vertraege = vertraege; }
    @GetMapping("/{number}")
    public ResponseEntity<Vertrag> policy(@PathVariable String number) {
        return ResponseEntity.of(vertraege.findById(number));
    }
}
