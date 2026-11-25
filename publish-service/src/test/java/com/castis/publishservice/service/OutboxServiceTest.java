package com.castis.publishservice.service;

import com.castis.publishservice.client.BeServiceClient;
import com.castis.publishservice.dto.PublishDetailDTO;
import com.castis.publishservice.dto.queue.PublishQueueRequest;
import com.castis.publishservice.entity.ExtPin;
import com.castis.publishservice.entity.OutboxEvent;
import com.castis.publishservice.entity.Voucher;
import com.castis.publishservice.exception.defineException.ServerRuntimeException;
import com.castis.publishservice.producer.RabbitMQProducer;
import com.castis.publishservice.repository.ExtPinRepository;
import com.castis.publishservice.repository.OutboxEventRepository;
import com.castis.publishservice.repository.VoucherRepository;
import com.castis.publishservice.utils.enum_template.ExtPinStatus;
import com.castis.publishservice.utils.status.OutboxEventType;
import com.castis.publishservice.utils.status.OutboxStatus;
import com.castis.publishservice.utils.status.PublishDetailStatus;
import com.castis.publishservice.utils.status.PublishStatus;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Collections;
import java.util.Date;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class OutboxServiceTest {

    @Mock
    private OutboxEventRepository outboxEventRepository;
    @Mock
    private ExtPinService extPinService;
    @Mock
    private ExtPinRepository extPinRepository;
    @Mock
    private PublishDetailService detailService;
    @Mock
    private PublishService publishService;
    @Mock
    private VoucherRepository voucherRepository;
    @Mock
    private RabbitMQProducer rabbitMQProducer;
    @Mock
    private BeServiceClient beServiceClient;

    @InjectMocks
    private OutboxService outboxService;

    @Test
    void commitPublishAndEnqueueOutbox_updatesStateAndSavesPendingEvent() {
        ExtPin pin = new ExtPin();
        pin.setId(10L);
        pin.setStatus(ExtPinStatus.AVAILABLE);

        PublishDetailDTO detail = new PublishDetailDTO();
        detail.setPublishDtlId(100L);

        PublishQueueRequest request = new com.google.gson.Gson().fromJson("{\"id\":55}", PublishQueueRequest.class);

        outboxService.commitPublishAndEnqueueOutbox(55L, List.of(pin), List.of(detail), request);

        assertEquals(ExtPinStatus.USED, pin.getStatus());
        assertEquals(PublishDetailStatus.END_PUB, detail.getPublishStatusCd());
        verify(extPinService).updateExtPins(List.of(pin));
        verify(detailService).saveAll(List.of(detail));
        verify(publishService).updatePublishStatus(55L, PublishStatus.GENERATING);

        ArgumentCaptor<OutboxEvent> captor = ArgumentCaptor.forClass(OutboxEvent.class);
        verify(outboxEventRepository).save(captor.capture());
        OutboxEvent saved = captor.getValue();
        assertEquals("55", saved.getAggregateId());
        assertEquals(OutboxEventType.PUBLISH_VOUCHER, saved.getEventType());
        assertEquals(OutboxStatus.PENDING, saved.getStatus());
    }

    @Test
    void processPendingOutboxBatch_marksSentOnAck_andBackoffsOnError() {
        OutboxEvent publishEvent = OutboxEvent.builder()
                .id(1L)
                .aggregateId("55")
                .eventType(OutboxEventType.PUBLISH_VOUCHER)
                .payload("{\"id\":55}")
                .status(OutboxStatus.PENDING)
                .retryCount(0)
                .maxRetry(5)
                .nextRetryAt(new Date())
                .build();

        when(outboxEventRepository.findPendingEventsForUpdate(anyInt())).thenReturn(List.of(publishEvent));

        // 1. NACK / network error -> retryCount increments, stays PENDING
        doThrow(new ServerRuntimeException("RabbitMQ NACK")).when(rabbitMQProducer).publishEvoucherWithConfirm(any());
        outboxService.processPendingOutboxBatch(10, 5L);

        assertEquals(OutboxStatus.PENDING, publishEvent.getStatus());
        assertEquals(1, publishEvent.getRetryCount());
        assertNotNull(publishEvent.getLastError());

        // 2. ACK -> marks SENT
        doNothing().when(rabbitMQProducer).publishEvoucherWithConfirm(any());
        outboxService.processPendingOutboxBatch(10, 5L);

        assertEquals(OutboxStatus.SENT, publishEvent.getStatus());
        assertNull(publishEvent.getLastError());
    }

    @Test
    void handleGenerateFailureCompensation_releasesExtPinsAndEnqueuesRevertEvent() {
        Voucher voucher = Voucher.builder().id("EV-001").publishId(77L).extPinId(99L).build();
        ExtPin pin = new ExtPin();
        pin.setId(99L);
        pin.setStatus(ExtPinStatus.USED);

        when(voucherRepository.findAllByPublishId(77L)).thenReturn(List.of(voucher));
        when(extPinRepository.findAllById(List.of(99L))).thenReturn(List.of(pin));
        when(outboxEventRepository.existsByAggregateIdAndEventType("77", OutboxEventType.REVERT_VOUCHER)).thenReturn(false);

        outboxService.handleGenerateFailureCompensation(77L);

        assertEquals(ExtPinStatus.AVAILABLE, pin.getStatus());
        verify(extPinRepository).saveAll(List.of(pin));

        ArgumentCaptor<OutboxEvent> captor = ArgumentCaptor.forClass(OutboxEvent.class);
        verify(outboxEventRepository).save(captor.capture());
        assertEquals(OutboxEventType.REVERT_VOUCHER, captor.getValue().getEventType());
        assertEquals("[\"EV-001\"]", captor.getValue().getPayload());
    }

    @Test
    void processPendingOutboxBatch_dispatchesRevertVoucherToBe() {
        OutboxEvent revertEvent = OutboxEvent.builder()
                .id(2L)
                .aggregateId("77")
                .eventType(OutboxEventType.REVERT_VOUCHER)
                .payload("[\"EV-001\",\"EV-002\"]")
                .status(OutboxStatus.PENDING)
                .retryCount(0)
                .maxRetry(5)
                .nextRetryAt(new Date())
                .build();

        when(outboxEventRepository.findPendingEventsForUpdate(anyInt())).thenReturn(Collections.singletonList(revertEvent));

        outboxService.processPendingOutboxBatch(10, 5L);

        verify(beServiceClient).revertVoucher(List.of("EV-001", "EV-002"));
        assertEquals(OutboxStatus.SENT, revertEvent.getStatus());
    }
}
