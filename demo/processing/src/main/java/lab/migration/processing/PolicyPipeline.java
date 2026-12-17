package lab.migration.processing;

import lab.migration.mapping.*;
import lab.migration.domain.*;
import lab.migration.storage.Vertrag;
import org.springframework.stereotype.Service;

@Service
public class PolicyPipeline {
    private final PolicyAssembler assembler;
    private final EventMapper events;
    public PolicyPipeline(PolicyAssembler assembler, EventMapper events) {
        this.assembler = assembler;
        this.events = events;
    }
    public MappedPolicy transform(HostPolicy row) {
        Vertrag target = assembler.map(row);
        return new MappedPolicy(target, events.event(target));
    }
}
