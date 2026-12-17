package lab.migration.processing;

import lab.migration.storage.Vertrag;
import lab.migration.domain.PolicyEvent;

public record MappedPolicy(Vertrag vertrag, PolicyEvent event) {}
