package lab.migration.host;

import org.springframework.batch.item.file.builder.FlatFileItemReaderBuilder;
import org.springframework.core.io.*;

public class HostReaderFactory {
    public HostContractReader create(String file) {
        Resource input = file.isBlank() ? new ClassPathResource("host.csv") : new FileSystemResource(file);
        var expected = HostLayout.HEADER.iterator();
        return new HostContractReader(new FlatFileItemReaderBuilder<HostRecord>()
                .name("hostContracts").resource(input).encoding("UTF-8")
                .linesToSkip(HostLayout.HEADER.size()).skippedLinesCallback(line -> {
                    if (!expected.next().equals(line)) throw new IllegalArgumentException("HOST_HEADER");
                }).lineMapper(new HostLineMapper()).saveState(true).build());
    }
}
