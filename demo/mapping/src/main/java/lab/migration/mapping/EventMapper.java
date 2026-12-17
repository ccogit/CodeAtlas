package lab.migration.mapping;

import org.mapstruct.*;
import lab.migration.domain.PolicyEvent;
import lab.migration.storage.Policy;

@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.ERROR)
public interface EventMapper {
    PolicyEvent event(Policy policy);
}
