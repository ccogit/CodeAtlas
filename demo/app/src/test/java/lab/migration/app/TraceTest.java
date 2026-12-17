package lab.migration.app;

import lab.migration.mapping.*;
import lab.migration.storage.*;
import lab.migration.host.HostReaderFactory;
import org.junit.jupiter.api.*;
import org.springframework.batch.item.ExecutionContext;
import jakarta.persistence.*;
import java.util.*;

class TraceTest {
    private static final Map<Class<?>, Integer> INSTANCES = Map.of(Vertrag.class, 1, Vorgang.class, 1,
            Partner.class, 1, Beitrag.class, 1, Risiko.class, 2, Deckung.class, 3, Selbstbeteiligung.class, 3);

    @Test
    void everyPersistedAttributeHasOneWitnessPerObject() throws Exception {
        var reader = new HostReaderFactory().create("");
        reader.open(new ExecutionContext());
        var raw = reader.read().policy();
        reader.close();
        var trace = new TraceSnapshot().inspect(raw, new PolicyAssembler().map(raw));
        var expected = new TreeMap<String, Integer>();
        INSTANCES.forEach((type, count) -> {
            for (var field : type.getDeclaredFields()) {
                var column = field.getAnnotation(Column.class);
                if (column != null) expected.put(type.getAnnotation(Table.class).name() + "." + column.name(), count);
            }
        });
        var actual = new TreeMap<String, Integer>();
        var unique = new HashSet<String>();
        for (var step : trace.fields()) {
            actual.merge(step.target(), 1, Integer::sum);
            Assertions.assertTrue(unique.add(step.instance() + " " + step.target()));
        }
        Assertions.assertEquals(expected, actual);
    }
}
