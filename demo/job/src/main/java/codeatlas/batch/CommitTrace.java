package codeatlas.batch;

import java.util.*;
import java.util.function.*;
import java.time.Instant;
import org.springframework.batch.core.annotation.*;
import org.springframework.batch.core.scope.context.StepSynchronizationManager;
import org.springframework.batch.item.Chunk;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.*;
import org.springframework.transaction.support.*;

/** One instance per chunk step. Bind only values approved for local evidence export. */
public final class CommitTrace<I,O> {
    public record Probe(String origin, String source, String target, String column,
                        String key, Object input, Object expected, String sql, Object... args) {}
    public record Observation(String job, String step, long execution, String time,
                              String origin, String source, String target, String column,
                              String key, String input, String expected, String stored, String status) {}
    private final BiFunction<I,O,List<Probe>> bind;
    private final Consumer<Observation> output;
    private final JdbcTemplate db;
    private final TransactionTemplate read;

    public CommitTrace(JdbcTemplate db, PlatformTransactionManager tx,
                       BiFunction<I,O,List<Probe>> bind, Consumer<Observation> output) {
        this.db=db;
        this.bind=bind;
        this.output=output;
        read=new TransactionTemplate(tx);
        read.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
        read.setReadOnly(true);
    }

    private final class Pending implements TransactionSynchronization {
        final IdentityHashMap<O,List<Probe>> processed=new IdentityHashMap<>();
        final List<Probe> written=new ArrayList<>();
        final Set<Probe> absent=Collections.newSetFromMap(new IdentityHashMap<>());
        final CommitTrace<I,O> owner=CommitTrace.this;
        final org.springframework.batch.core.StepExecution run=
            Objects.requireNonNull(StepSynchronizationManager.getContext()).getStepExecution();

        @Override public void afterCommit() {
            for (Probe p:written) {
                String status="UNVERIFIED";
                Object value=null;
                try {
                    var rows=query(p);
                    if (rows.size()==1) {
                        value=rows.getFirst();
                        boolean same=value instanceof Number && p.expected instanceof Number
                            ? new java.math.BigDecimal(value.toString()).compareTo(new java.math.BigDecimal(p.expected.toString()))==0
                            : Objects.equals(value,p.expected);
                        status=!same?"MISMATCH":absent.contains(p)?"INSERTED":"PRESENT";
                    } else status=rows.isEmpty()?"MISSING":"AMBIGUOUS";
                } catch (RuntimeException ignored) { /* No positive evidence on query failure. */ }
                output.accept(new Observation(run.getJobExecution().getJobInstance().getJobName(),
                    run.getStepName(),run.getId(),Instant.now().toString(),p.origin,p.source,p.target,p.column,
                    p.key,String.valueOf(p.input),String.valueOf(p.expected),String.valueOf(value),status));
            }
        }
    }

    private List<Object> query(Probe p) {
        return read.execute(s -> db.query(p.sql,(rs,i)->rs.getObject(1),p.args));
    }

    @SuppressWarnings("unchecked")
    private Pending pending() {
        if (!TransactionSynchronizationManager.isActualTransactionActive())
            throw new IllegalStateException("CommitTrace requires a transactional chunk");
        for (var sync:TransactionSynchronizationManager.getSynchronizations())
            if (sync instanceof CommitTrace<?,?>.Pending p && p.owner==this) return (Pending)p;
        var state=new Pending();
        TransactionSynchronizationManager.registerSynchronization(state);
        return state;
    }

    @AfterProcess
    public void processed(I input,O result) {
        if (result!=null) pending().processed.put(result,List.copyOf(bind.apply(input,result)));
    }

    @BeforeWrite
    public void before(Chunk<? extends O> items) {
        var state=pending();
        for (O item:items) for (var p:state.processed.getOrDefault(item,List.of()))
            if (query(p).isEmpty()) state.absent.add(p);
    }

    @AfterWrite
    public void written(Chunk<? extends O> items) {
        var state=pending();
        for (O item:items) state.written.addAll(state.processed.getOrDefault(item,List.of()));
    }
}

