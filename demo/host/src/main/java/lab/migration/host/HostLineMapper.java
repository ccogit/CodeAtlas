package lab.migration.host;

import lab.migration.domain.HostLine;
import org.springframework.batch.item.file.LineMapper;

public class HostLineMapper implements LineMapper<HostLine> {
    private final HostDecoder decoder = new HostDecoder();
    public HostLine mapLine(String text, int line) {
        return new HostLine(line, decoder.decode(text));
    }
}
