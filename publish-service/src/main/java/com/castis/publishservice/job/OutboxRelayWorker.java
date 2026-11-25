package com.castis.publishservice.job;

import com.castis.publishservice.service.OutboxService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@Slf4j
@RequiredArgsConstructor
public class OutboxRelayWorker {

    private final OutboxService outboxService;

    @Value("${outbox.enabled:true}")
    private boolean outboxEnabled;

    @Value("${outbox.batch-size:20}")
    private int batchSize;

    @Value("${outbox.base-backoff-sec:5}")
    private long baseBackoffSec;

    @Scheduled(fixedDelayString = "${outbox.poll-interval-ms:2000}")
    public void pollAndRelayOutboxEvents() {
        if (!outboxEnabled) {
            return;
        }
        try {
            int processed = outboxService.processPendingOutboxBatch(batchSize, baseBackoffSec);
            if (processed > 0) {
                log.info("OutboxRelayWorker processed {} outbox event(s)", processed);
            }
        } catch (Exception e) {
            log.error("Unexpected error in OutboxRelayWorker: {}", e.getMessage(), e);
        }
    }
}
