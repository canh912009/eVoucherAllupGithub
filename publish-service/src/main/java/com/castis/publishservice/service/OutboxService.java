package com.castis.publishservice.service;

import com.castis.publishservice.client.BeServiceClient;
import com.castis.publishservice.dto.PublishDetailDTO;
import com.castis.publishservice.dto.queue.PublishQueueRequest;
import com.castis.publishservice.entity.ExtPin;
import com.castis.publishservice.entity.OutboxEvent;
import com.castis.publishservice.entity.Voucher;
import com.castis.publishservice.producer.RabbitMQProducer;
import com.castis.publishservice.repository.ExtPinRepository;
import com.castis.publishservice.repository.OutboxEventRepository;
import com.castis.publishservice.repository.VoucherRepository;
import com.castis.publishservice.utils.enum_template.ExtPinStatus;
import com.castis.publishservice.utils.status.OutboxEventType;
import com.castis.publishservice.utils.status.OutboxStatus;
import com.castis.publishservice.utils.status.PublishDetailStatus;
import com.castis.publishservice.utils.status.PublishStatus;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.CollectionUtils;

import java.lang.reflect.Type;
import java.util.Date;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

@Service
@Slf4j
@RequiredArgsConstructor
public class OutboxService {
    private static final Gson GSON = new GsonBuilder()
            .serializeNulls()
            .setDateFormat("yyyy-MM-dd HH:mm:ss")
            .create();
    private static final Type STRING_LIST_TYPE = new TypeToken<List<String>>() {}.getType();

    private final OutboxEventRepository outboxEventRepository;
    private final ExtPinService extPinService;
    private final ExtPinRepository extPinRepository;
    private final PublishDetailService detailService;
    private final PublishService publishService;
    private final VoucherRepository voucherRepository;
    private final RabbitMQProducer rabbitMQProducer;
    private final BeServiceClient beServiceClient;

    /**
     * Atomically updates ExtPins, PublishDetails, Publish status, and inserts
     * the PUBLISH_VOUCHER outbox event in a single MariaDB transaction.
     */
    @Transactional
    public void commitPublishAndEnqueueOutbox(Long publishId,
                                              List<ExtPin> extPins,
                                              List<PublishDetailDTO> detailList,
                                              PublishQueueRequest publishRequest) {
        if (!CollectionUtils.isEmpty(extPins)) {
            extPins.forEach(o -> o.setStatus(ExtPinStatus.USED));
            log.info("Update ext pins status to USED for publishId={}, count={}", publishId, extPins.size());
            extPinService.updateExtPins(extPins);
        }

        if (!CollectionUtils.isEmpty(detailList)) {
            detailList.forEach(o -> o.setPublishStatusCd(PublishDetailStatus.END_PUB));
            detailService.saveAll(detailList);
        }

        publishService.updatePublishStatus(publishId, PublishStatus.GENERATING);

        OutboxEvent event = OutboxEvent.builder()
                .aggregateId(String.valueOf(publishId))
                .eventType(OutboxEventType.PUBLISH_VOUCHER)
                .payload(GSON.toJson(publishRequest))
                .status(OutboxStatus.PENDING)
                .retryCount(0)
                .maxRetry(5)
                .nextRetryAt(new Date())
                .build();
        outboxEventRepository.save(event);
        log.info("Enqueued PUBLISH_VOUCHER outbox event for publishId={}", publishId);
    }

    /**
     * Atomically compensates a local failure during publish-service processing:
     * marks PublishDetails as FAIL_PUB, releases ExtPins to AVAILABLE, and enqueues
     * a REVERT_VOUCHER outbox event if vouchers were already created on BE.
     */
    @Transactional
    public void compensatePublishFailure(Long publishId,
                                         List<ExtPin> extPins,
                                         List<PublishDetailDTO> detailList,
                                         List<String> createdEvs) {
        if (!CollectionUtils.isEmpty(detailList)) {
            detailList.forEach(o -> o.setPublishStatusCd(PublishDetailStatus.FAIL_PUB));
            detailService.saveAll(detailList);
        }

        if (!CollectionUtils.isEmpty(extPins)) {
            extPins.forEach(o -> o.setStatus(ExtPinStatus.AVAILABLE));
            extPinService.updateExtPins(extPins);
        }

        enqueueRevertEvent(publishId, createdEvs);
    }

    /**
     * Closed-loop compensation triggered when evoucher-service-fe reports FAIL_GENERATING
     * or when the reconciliation job detects a stuck publish with orphaned vouchers.
     */
    @Transactional
    public void handleGenerateFailureCompensation(Long publishId) {
        if (publishId == null) {
            return;
        }
        List<Voucher> vouchers = voucherRepository.findAllByPublishId(publishId);
        if (CollectionUtils.isEmpty(vouchers)) {
            log.info("No vouchers found in MariaDB for publishId={}, skipping revert outbox", publishId);
            return;
        }

        List<Long> extPinIds = vouchers.stream()
                .map(Voucher::getExtPinId)
                .filter(Objects::nonNull)
                .distinct()
                .collect(Collectors.toList());
        if (!extPinIds.isEmpty()) {
            List<ExtPin> extPins = extPinRepository.findAllById(extPinIds);
            extPins.forEach(pin -> pin.setStatus(ExtPinStatus.AVAILABLE));
            extPinRepository.saveAll(extPins);
            log.info("Released {} ExtPins back to AVAILABLE for publishId={}", extPins.size(), publishId);
        }

        List<String> evs = vouchers.stream()
                .map(Voucher::getId)
                .collect(Collectors.toList());
        enqueueRevertEvent(publishId, evs);
    }

    @Transactional
    public void enqueueRevertEvent(Long publishId, List<String> evs) {
        if (publishId == null || CollectionUtils.isEmpty(evs)) {
            return;
        }
        String aggregateId = String.valueOf(publishId);
        if (outboxEventRepository.existsByAggregateIdAndEventType(aggregateId, OutboxEventType.REVERT_VOUCHER)) {
            log.info("REVERT_VOUCHER outbox event already exists for publishId={}, skipping duplicate", publishId);
            return;
        }
        OutboxEvent revertEvent = OutboxEvent.builder()
                .aggregateId(aggregateId)
                .eventType(OutboxEventType.REVERT_VOUCHER)
                .payload(GSON.toJson(evs))
                .status(OutboxStatus.PENDING)
                .retryCount(0)
                .maxRetry(5)
                .nextRetryAt(new Date())
                .build();
        outboxEventRepository.save(revertEvent);
        log.info("Enqueued REVERT_VOUCHER outbox event for publishId={}, evCount={}", publishId, evs.size());
    }

    /**
     * Polls and dispatches pending outbox events using FOR UPDATE SKIP LOCKED.
     */
    @Transactional
    public int processPendingOutboxBatch(int batchSize, long baseBackoffSec) {
        List<OutboxEvent> events = outboxEventRepository.findPendingEventsForUpdate(batchSize);
        if (CollectionUtils.isEmpty(events)) {
            return 0;
        }

        for (OutboxEvent event : events) {
            try {
                dispatchEvent(event);
                event.setStatus(OutboxStatus.SENT);
                event.setLastError(null);
                outboxEventRepository.save(event);
                log.info("Outbox event id={} type={} aggregateId={} marked as SENT",
                        event.getId(), event.getEventType(), event.getAggregateId());
            } catch (Exception e) {
                int nextRetryCount = (event.getRetryCount() == null ? 0 : event.getRetryCount()) + 1;
                int maxRetry = event.getMaxRetry() == null ? 5 : event.getMaxRetry();
                event.setRetryCount(nextRetryCount);
                event.setLastError(truncateError(e.getMessage()));

                if (nextRetryCount >= maxRetry) {
                    event.setStatus(OutboxStatus.FAILED);
                    log.error("Outbox event id={} type={} aggregateId={} reached maxRetry={} -> FAILED. error={}",
                            event.getId(), event.getEventType(), event.getAggregateId(), maxRetry, e.getMessage(), e);
                } else {
                    long delaySec = baseBackoffSec * (1L << Math.min(nextRetryCount - 1, 10));
                    event.setNextRetryAt(new Date(System.currentTimeMillis() + delaySec * 1000L));
                    log.warn("Outbox event id={} type={} aggregateId={} failed (attempt {}/{}), retry in {}s. error={}",
                            event.getId(), event.getEventType(), event.getAggregateId(), nextRetryCount, maxRetry, delaySec, e.getMessage());
                }
                outboxEventRepository.save(event);
            }
        }
        return events.size();
    }

    private void dispatchEvent(OutboxEvent event) {
        if (event.getEventType() == OutboxEventType.PUBLISH_VOUCHER) {
            PublishQueueRequest request = GSON.fromJson(event.getPayload(), PublishQueueRequest.class);
            rabbitMQProducer.publishEvoucherWithConfirm(request);
        } else if (event.getEventType() == OutboxEventType.REVERT_VOUCHER) {
            List<String> evs = GSON.fromJson(event.getPayload(), STRING_LIST_TYPE);
            if (!CollectionUtils.isEmpty(evs)) {
                beServiceClient.revertVoucher(evs);
            }
        } else {
            throw new IllegalArgumentException("Unsupported outbox event type: " + event.getEventType());
        }
    }

    private String truncateError(String msg) {
        if (msg == null) {
            return "Unknown error";
        }
        return msg.length() > 2000 ? msg.substring(0, 2000) : msg;
    }
}
