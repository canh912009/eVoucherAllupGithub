package com.castis.publishservice.producer;

import com.castis.publishservice.dto.queue.PublishQueueRequest;
import com.castis.publishservice.exception.defineException.ServerRuntimeException;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.connection.CorrelationData;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.UUID;
import java.util.concurrent.TimeUnit;

/**
 * RabbitMQProducer
 *
 * @author by daont on 08/05/2023
 * @project publish-service
 */

@Slf4j
@Component
@RequiredArgsConstructor
public class RabbitMQProducer {
    private static final Gson gson = new GsonBuilder().serializeNulls().setDateFormat("yyyy-MM-dd HH:mm:ss").create();

    @Value("${rabbitmq.exchange}")
    private String exchange;

    @Value("${rabbitmq.routing-key.create-message}")
    private String routingKey;

    @Value("${rabbitmq.confirm-timeout-sec:10}")
    private long confirmTimeoutSec;

    private final RabbitTemplate rabbitTemplate;

    public void publishEvoucher(PublishQueueRequest message) {
        log.info("Queue {} sent\n{}", routingKey, gson.toJson(message));
        rabbitTemplate.convertAndSend(exchange, routingKey, message);
        log.info("Publish voucher successfully");
        log.info("=================================================");
    }

    public void publishEvoucherWithConfirm(PublishQueueRequest message) {
        String correlationId = UUID.randomUUID().toString();
        CorrelationData correlationData = new CorrelationData(correlationId);
        log.info("Queue {} sending with confirm correlationId={}", routingKey, correlationId);
        rabbitTemplate.convertAndSend(exchange, routingKey, message, correlationData);
        try {
            CorrelationData.Confirm confirm = correlationData.getFuture().get(confirmTimeoutSec, TimeUnit.SECONDS);
            if (confirm == null || !confirm.isAck()) {
                String reason = confirm != null ? confirm.getReason() : "null confirm";
                throw new ServerRuntimeException("RabbitMQ NACK for correlationId=" + correlationId + ", reason=" + reason);
            }
            log.info("Queue {} confirmed ACK correlationId={}", routingKey, correlationId);
        } catch (ServerRuntimeException e) {
            throw e;
        } catch (Exception e) {
            if (e instanceof InterruptedException) {
                Thread.currentThread().interrupt();
            }
            throw new ServerRuntimeException("Failed to receive RabbitMQ confirm for correlationId=" + correlationId + ": " + e.getMessage(), e);
        }
    }
}
