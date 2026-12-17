package lab.migration.app;

import lab.migration.mapping.*;
import lab.migration.storage.Policy;
import lab.migration.host.HostDecoder;
import org.junit.jupiter.api.*;
import jakarta.persistence.Column;
import org.springframework.core.io.ClassPathResource;
import java.util.HashSet;

class TraceTest {
    @Test
    void everyPersistedAttributeHasOneWitness() throws Exception {
        try (var lines = new java.io.BufferedReader(new java.io.InputStreamReader(
                new ClassPathResource("host.csv").getInputStream(), java.nio.charset.StandardCharsets.UTF_8))) {
            lines.readLine();
            var raw = new HostDecoder().decode(lines.readLine());
            var policy = new PolicyAssembler().map(raw);
            var trace = new TraceSnapshot().inspect(raw, policy);
            var expected = new HashSet<String>();
            for (var field : Policy.class.getDeclaredFields()) {
                var column = field.getAnnotation(Column.class);
                if (column != null) expected.add("policy." + column.name());
            }
            Assertions.assertEquals(expected.size(), trace.fields().size());
            for (var step : trace.fields()) Assertions.assertTrue(expected.remove(step.target()));
            Assertions.assertTrue(expected.isEmpty());
        }
    }
}
