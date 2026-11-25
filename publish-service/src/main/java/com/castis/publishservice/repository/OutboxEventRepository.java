package com.castis.publishservice.repository;

import com.castis.publishservice.entity.OutboxEvent;
import com.castis.publishservice.utils.status.OutboxEventType;
import com.castis.publishservice.utils.status.OutboxStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface OutboxEventRepository extends JpaRepository<OutboxEvent, Long> {

    @Query(value = "SELECT * FROM TB_OUTBOX_EVENT " +
            "WHERE status = 'PENDING' AND next_retry_at <= NOW() " +
            "ORDER BY id ASC LIMIT :batchSize FOR UPDATE SKIP LOCKED",
            nativeQuery = true)
    List<OutboxEvent> findPendingEventsForUpdate(@Param("batchSize") int batchSize);

    boolean existsByAggregateIdAndEventType(String aggregateId, OutboxEventType eventType);

    List<OutboxEvent> findByStatus(OutboxStatus status);
}
