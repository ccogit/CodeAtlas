package lab.migration.app;

import lab.migration.mapping.*;
import lab.migration.storage.*;
import lab.migration.host.HostDecoder;
import org.junit.jupiter.api.*;
import jakarta.persistence.*;
import org.springframework.core.io.ClassPathResource;
import java.util.*;

class TraceTest {
    @Test
    void everyPersistedAttributeHasOneWitness() throws Exception {
        try (var lines = new java.io.BufferedReader(new java.io.InputStreamReader(
                new ClassPathResource("host.csv").getInputStream(), java.nio.charset.StandardCharsets.UTF_8))) {
            lines.readLine();
            var raw = new HostDecoder().decode(lines.readLine());
            var vertrag = new PolicyAssembler().map(raw);
            var trace = new TraceSnapshot().inspect(raw, vertrag);
            var expected = new HashSet<String>();
            for (var type : List.of(Vertrag.class, Vorgang.class, Partner.class, Risiko.class, Beitrag.class,
                    Deckung.class, Selbstbeteiligung.class)) {
                for (var field : type.getDeclaredFields()) {
                    var column = field.getAnnotation(Column.class);
                    if (column != null) expected.add(type.getAnnotation(Table.class).name() + "." + column.name());
                }
            }
            Assertions.assertEquals(expected.size(), trace.fields().size());
            for (var step : trace.fields()) Assertions.assertTrue(expected.remove(step.target()));
            Assertions.assertTrue(expected.isEmpty());
        }
    }
}
