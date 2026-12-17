package lab.migration.app;

import org.junit.jupiter.api.*;
import org.springframework.batch.item.ExecutionContext;
import lab.migration.domain.*;
import lab.migration.host.*;
import java.nio.file.*;
import java.util.*;

class HostDecoderTest {
    private static List<HostRecord> records(String... lines) {
        var mapper = new HostLineMapper();
        var result = new ArrayList<HostRecord>();
        for (String line : lines) result.add(mapper.mapLine(line, result.size() + 1));
        return result;
    }

    /** Collects every text component and checks that it sits in the object named by its column. */
    private static void collect(Object segment, List<String> columns) throws Exception {
        String object = segment.getClass().getSimpleName().substring("Host".length()).toUpperCase(Locale.ROOT);
        for (var field : segment.getClass().getRecordComponents()) {
            Object value = field.getAccessor().invoke(segment);
            if (value instanceof String column) {
                Assertions.assertTrue(column.startsWith(object + "."), column + " in " + object);
                columns.add(column);
            } else if (value instanceof List<?> children) {
                for (Object child : children) collect(child, columns);
            } else collect(value, columns);
        }
    }

    @Test
    void allPositionsAreUnique() throws Exception {
        var expected = new ArrayList<String>();
        var lines = new ArrayList<String>();
        for (String header : HostLayout.HEADER) {
            var names = List.of(header.split(";"));
            expected.addAll(names.subList(1, names.size()));
            lines.add(header.replaceFirst("SATZART", names.get(1).split("\\.")[0]));
        }
        var actual = new ArrayList<String>();
        collect(new HostDecoder().decode(records(lines.toArray(String[]::new))), actual);
        Assertions.assertEquals(expected, actual);
    }

    @Test
    void coveragesBelongToPrecedingRisk() {
        var policy = new HostDecoder().decode(records("VERTRAG;1;01;k;20240101;99991231;A", "VORGANG;1",
                "PARTNER;1;", "BEITRAG;1;M;", "RISIKO;1;01234;D", "DECKUNG;HP;100", "SELBSTBETEILIGUNG;1",
                "DECKUNG;TK;200", "SELBSTBETEILIGUNG;2", "RISIKO;2;56789;D", "DECKUNG;VK;300", "SELBSTBETEILIGUNG;3"));
        Assertions.assertEquals(List.of(
                new HostRisiko("1", "01234", "D", List.of(
                        new HostDeckung("HP", "100", new HostSelbstbeteiligung("1")),
                        new HostDeckung("TK", "200", new HostSelbstbeteiligung("2")))),
                new HostRisiko("2", "56789", "D", List.of(
                        new HostDeckung("VK", "300", new HostSelbstbeteiligung("3"))))), policy.risiken());
    }

    @Test
    void rejectsBrokenStructure() {
        Assertions.assertThrows(HostStructureException.class, () -> records("VERTRAG;123;456"));
        Assertions.assertThrows(HostStructureException.class, () -> records("ZUSATZ;1"));
        Assertions.assertThrows(HostStructureException.class, () -> new HostDecoder().decode(records("VORGANG;1")));
        Assertions.assertThrows(HostStructureException.class, () -> new HostDecoder().decode(records(
                "VERTRAG;1;01;k;20240101;99991231;A", "VORGANG;1", "PARTNER;1;", "BEITRAG;1;M;", "DECKUNG;HP;1")));
    }

    @Test
    void restartContinuesAtContractBoundary() throws Exception {
        var context = new ExecutionContext();
        var reader = new HostReaderFactory().create("");
        reader.open(context);
        reader.read();
        reader.read();
        reader.update(context);
        var expected = reader.read();
        reader.close();
        var restarted = new HostReaderFactory().create("");
        restarted.open(context);
        Assertions.assertEquals(expected, restarted.read());
        restarted.close();
    }

    @Test
    void rejectsForeignHeader(@org.junit.jupiter.api.io.TempDir Path folder) throws Exception {
        Path file = Files.writeString(folder.resolve("old.csv"), "VTR_NR;KD_NR\n1;2\n");
        var reader = new HostReaderFactory().create(file.toString());
        Assertions.assertThrows(Exception.class, () -> reader.open(new ExecutionContext()));
        reader.close();
    }
}
