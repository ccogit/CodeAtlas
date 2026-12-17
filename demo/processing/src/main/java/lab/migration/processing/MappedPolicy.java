package lab.migration.processing;

import lab.migration.storage.Policy;
import lab.migration.domain.PolicyEvent;

public record MappedPolicy(Policy policy, PolicyEvent event) {}
