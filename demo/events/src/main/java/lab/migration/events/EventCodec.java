package lab.migration.events;

import lab.migration.domain.PolicyEvent;

public class EventCodec {
    public String encode(PolicyEvent event) {
        return String.join("|", event.policyNumber(), Long.toString(event.revision()),
                event.status(), event.annualPremium());
    }
}
