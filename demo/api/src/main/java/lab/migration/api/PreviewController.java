package lab.migration.api;

import lab.migration.mapping.*;
import lab.migration.domain.*;
import lab.migration.rules.ArchiveFilter;
import lab.migration.storage.Vertrag;
import org.springframework.web.bind.annotation.*;

@RestController
public class PreviewController {
    private final PolicyAssembler assembler;
    private final TraceSnapshot snapshot = new TraceSnapshot();
    private final ArchiveFilter filter = new ArchiveFilter();
    public PreviewController(PolicyAssembler assembler) { this.assembler = assembler; }

    @PostMapping("/preview")
    public PolicyTrace preview(@RequestBody HostPolicy row) {
        if (filter.archived(row)) throw new BadRecord("ARCHIVED");
        Vertrag vertrag = assembler.map(row);
        return snapshot.inspect(row, vertrag);
    }
    @ExceptionHandler(BadRecord.class)
    @ResponseStatus(org.springframework.http.HttpStatus.UNPROCESSABLE_ENTITY)
    public String reject(BadRecord error) { return error.getMessage(); }
}
