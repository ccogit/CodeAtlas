package lab.migration.app;

import org.junit.jupiter.api.*;
import lab.migration.domain.*;
import lab.migration.host.*;

class HostDecoderTest {
    @Test
    void rejectsTruncatedRows() {
        Assertions.assertThrows(BadRecord.class, () -> new HostDecoder().decode("123;456"));
    }
    @Test
    void allPositionsAreUnique() throws Exception {
        var input = new HostDecoder().decode(HostLayout.HEADER);
        String[] names = HostLayout.HEADER.split(";");
        var fields = HostPolicy.class.getRecordComponents();
        Assertions.assertEquals(names.length, fields.length);
        for (int i = 0; i < fields.length; i++)
            Assertions.assertEquals(names[i], fields[i].getAccessor().invoke(input));
    }
}
