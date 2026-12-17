package lab.migration.host;

import lab.migration.domain.HostStructureException;
import org.springframework.batch.item.file.LineMapper;
import java.util.List;

public class HostLineMapper implements LineMapper<HostRecord> {
    public HostRecord mapLine(String text, int line) {
        var parts = List.of(text.split(";", -1));
        String type = parts.get(0);
        int width = HostLayout.columns(type).size();
        if (width == 0) throw new HostStructureException(line, "unknown record type " + type);
        if (parts.size() != width + 1) throw new HostStructureException(line, "column count of " + type);
        return new HostRecord(line, type, parts.subList(1, parts.size()));
    }
}
