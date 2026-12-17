package lab.migration.rules;

import lab.migration.domain.HostPolicy;

public class ArchiveFilter {
    public boolean archived(HostPolicy row) { return "X".equals(row.vertrag().stateCode()); }
}
