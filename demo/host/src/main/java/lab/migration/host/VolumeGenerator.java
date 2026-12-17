package lab.migration.host;

import java.nio.file.*;
import java.io.IOException;

public class VolumeGenerator {
    public void write(Path path, long count) throws IOException {
        if (count < 1) throw new IllegalArgumentException("Expected a positive record count");
        var samples = new SamplePortfolio();
        try (var file = Files.newBufferedWriter(path, StandardOpenOption.CREATE_NEW)) {
            for (String header : HostLayout.HEADER) {
                file.write(header);
                file.newLine();
            }
            for (long i = 1; i <= count; i++) {
                for (String line : samples.records(i)) {
                    file.write(line);
                    file.newLine();
                }
            }
        }
    }
}
