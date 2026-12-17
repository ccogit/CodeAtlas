package lab.migration.app;

import org.junit.jupiter.api.*;
import lab.migration.domain.*;
import lab.migration.host.*;
import java.util.*;

class HostDecoderTest {
    @Test
    void rejectsTruncatedRows() {
        Assertions.assertThrows(BadRecord.class, () -> new HostDecoder().decode("123;456"));
    }
    @Test
    void allPositionsAreUnique() throws Exception {
        var input = new HostDecoder().decode(HostLayout.HEADER);
        var actual = new ArrayList<String>();
        for (var segment : HostPolicy.class.getRecordComponents()) {
            var values = segment.getAccessor().invoke(input);
            for (var field : segment.getType().getRecordComponents()) {
                String column = (String) field.getAccessor().invoke(values);
                Assertions.assertTrue(column.startsWith(segment.getName().toUpperCase(Locale.ROOT) + "."),
                        column + " in " + segment.getName());
                actual.add(column);
            }
        }
        Assertions.assertEquals(List.of(HostLayout.HEADER.split(";")), actual);
        Assertions.assertEquals(HostLayout.WIDTH, actual.size());
    }
}
