package com.castis.publishservice.job;

import com.castis.publishservice.entity.OutboxEvent;
import com.castis.publishservice.entity.Publish;
import com.castis.publishservice.repository.OutboxEventRepository;
import com.castis.publishservice.repository.PublishRepository;
import com.castis.publishservice.service.OutboxService;
import com.castis.publishservice.service.PublishService;
import com.castis.publishservice.utils.status.OutboxEventType;
import com.castis.publishservice.utils.status.OutboxStatus;
import com.castis.publishservice.utils.status.PublishStatus;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.redisson.api.RLock;
import org.redisson.api.RedissonClient;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.Date;
import java.util.List;
import java.util.concurrent.TimeUnit;

@Component
@Slf4j
@RequiredArgsConstructor
public class PublishReconciliationJob {

    private static final String RECONCILIATION_LOCK_KEY = "PUBLISH_RECONCILIATION_JOB_LOCK";

    private final PublishRepository publishRepository;
    private final OutboxEventRepository outboxEventRepository;
    private final OutboxService outboxService;
    private final PublishService publishService;
    @Qualifier("extPinClient")
    private final RedissonClient redissonClient;

    @Value("${reconciliation.enabled:true}")
    private boolean reconciliationEnabled;

    @Value("${reconciliation.stuck-threshold-minutes:15}")
    private long stuckThresholdMinutes;

    @Scheduled(cron = "${reconciliation.cron:0 */15 * * * *}")
    public void reconcileStuckPublishesAndFailedOutbox() {
        if (!reconciliationEnabled) {
            return;
        }
        RLock lock = redissonClient.getLock(RECONCILIATION_LOCK_KEY);
        boolean locked = false;
        try {
            locked = lock.tryLock(0, 10, TimeUnit.MINUTES);
            if (!locked) {
                log.debug("Another instance is currently running PublishReconciliationJob, skipping");
                return;
            }

            reconcileStuckPublishes();
            reportFailedOutboxEvents();
        } catch (Exception e) {
            if (e instanceof InterruptedException) {
                Thread.currentThread().interrupt();
            }
            log.error("Error running PublishReconciliationJob: {}", e.getMessage(), e);
        } finally {
            if (locked && lock.isHeldByCurrentThread()) {
                lock.unlock();
            }
        }
    }

    private void reconcileStuckPublishes() {
        Date cutoff = new Date(System.currentTimeMillis() - TimeUnit.MINUTES.toMillis(stuckThresholdMinutes));
        List<Publish> stuckPublishes = publishRepository.findByPublishStatusCodeAndUpdtDtBefore(PublishStatus.PUBLISHING, cutoff);
        if (stuckPublishes.isEmpty()) {
            return;
        }
        log.warn("Reconciliation found {} stuck PUBLISHING record(s) older than {} minutes",
                stuckPublishes.size(), stuckThresholdMinutes);

        for (Publish publish : stuckPublishes) {
            String aggregateId = String.valueOf(publish.getId());
            boolean hasPublishOutbox = outboxEventRepository.existsByAggregateIdAndEventType(
                    aggregateId, OutboxEventType.PUBLISH_VOUCHER);
            if (!hasPublishOutbox) {
                log.warn("Publish id={} stuck in PUBLISHING without PUBLISH_VOUCHER outbox -> compensating", publish.getId());
                publishService.updatePublishStatus(publish.getId(), PublishStatus.FAIL_PUBLISHING);
                outboxService.handleGenerateFailureCompensation(publish.getId());
            }
        }
    }

    private void reportFailedOutboxEvents() {
        List<OutboxEvent> failedEvents = outboxEventRepository.findByStatus(OutboxStatus.FAILED);
        if (!failedEvents.isEmpty()) {
            log.error("ALERT: Found {} FAILED outbox event(s) requiring operator attention. ids={}",
                    failedEvents.size(),
                    failedEvents.stream().map(OutboxEvent::getId).toArray());
        }
    }
}
