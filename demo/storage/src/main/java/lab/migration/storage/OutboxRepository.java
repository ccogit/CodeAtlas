package lab.migration.storage;

import org.springframework.data.jpa.repository.JpaRepository;

public interface OutboxRepository extends JpaRepository<Outbox, String> {
    java.util.List<Outbox> findTop100BySentFalseOrderByEventIdAsc();
    long countBySentTrue();
}
