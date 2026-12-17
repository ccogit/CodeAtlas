package lab.migration.host;

import lab.migration.domain.HostLine;
import org.springframework.batch.item.*;
import org.springframework.batch.item.support.SingleItemPeekableItemReader;
import java.util.ArrayList;

/**
 * Fasst alle Sätze eines Vertrags zu einem Item zusammen. Der nächste Satz VERTRAG wird nur vorausgelesen,
 * damit ein Restart am Anfang des Vertrags aufsetzt.
 */
public class HostContractReader implements ItemStreamReader<HostLine> {
    private final SingleItemPeekableItemReader<HostRecord> records = new SingleItemPeekableItemReader<>();
    private final HostDecoder decoder = new HostDecoder();

    public HostContractReader(ItemStreamReader<HostRecord> lines) { records.setDelegate(lines); }

    public HostLine read() throws Exception {
        HostRecord first = records.read();
        if (first == null) return null;
        var contract = new ArrayList<HostRecord>();
        contract.add(first);
        for (var next = records.peek(); next != null && !HostLayout.START.equals(next.type()); next = records.peek())
            contract.add(records.read());
        return new HostLine(first.line(), decoder.decode(contract));
    }
    public void open(ExecutionContext context) { records.open(context); }
    public void update(ExecutionContext context) { records.update(context); }
    public void close() { records.close(); }
}
