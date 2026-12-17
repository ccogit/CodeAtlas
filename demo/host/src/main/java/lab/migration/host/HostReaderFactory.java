package lab.migration.host;

import lab.migration.domain.HostLine;
import org.springframework.batch.item.file.FlatFileItemReader;
import org.springframework.batch.item.file.builder.FlatFileItemReaderBuilder;
import org.springframework.core.io.*;

public class HostReaderFactory {
    public FlatFileItemReader<HostLine> create(String file) {
        Resource input = file.isBlank() ? new ClassPathResource("host.csv") : new FileSystemResource(file);
        return new FlatFileItemReaderBuilder<HostLine>()
                .name("hostContracts").resource(input).encoding("UTF-8")
                .linesToSkip(1).skippedLinesCallback(line -> {
                    if (!HostLayout.HEADER.equals(line)) throw new IllegalArgumentException("HOST_HEADER");
                }).lineMapper(new HostLineMapper()).saveState(true).build();
    }
}
