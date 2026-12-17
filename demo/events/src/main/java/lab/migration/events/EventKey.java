package lab.migration.events;

import lab.migration.domain.PolicyEvent;

public class EventKey {
    public String of(PolicyEvent event) { return event.policyNumber() + ":" + event.revision(); }
}
