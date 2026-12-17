package lab.migration.mapping;

import org.mapstruct.*;
import lab.migration.domain.PolicyEvent;
import lab.migration.storage.Vertrag;

@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.ERROR)
public interface EventMapper {
    @Mapping(target = "revision", source = "vorgang.revision")
    @Mapping(target = "annualPremium", source = "beitrag.annualPremium")
    PolicyEvent event(Vertrag vertrag);
}
