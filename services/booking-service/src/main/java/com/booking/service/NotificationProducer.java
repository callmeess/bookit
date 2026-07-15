package com.booking.service;

import com.booking.dto.NotificationMessage;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;
import org.springframework.stereotype.Service;

import java.util.concurrent.CompletableFuture;

@Slf4j
@Service
@RequiredArgsConstructor
public class NotificationProducer {

    private final KafkaTemplate<String, Object> kafkaTemplate;

    private static final String NOTIFICATION_TOPIC = "booking.notifications";

    public void sendBookingNotification(NotificationMessage message) {
        log.info("Publishing notification to Kafka topic [{}]: {}", NOTIFICATION_TOPIC, message);
        try {
            CompletableFuture<SendResult<String, Object>> future = kafkaTemplate.send(
                    NOTIFICATION_TOPIC,
                    message.getBookingId().toString(),
                    message
            );
            future.whenComplete((result, ex) -> {
                if (ex != null) {
                    log.error("Failed to publish message to Kafka topic {}", NOTIFICATION_TOPIC, ex);
                } else {
                    log.info("Message sent to Kafka topic {} partition {} offset {}",
                            NOTIFICATION_TOPIC,
                            result.getRecordMetadata().partition(),
                            result.getRecordMetadata().offset());
                }
            });
        } catch (Exception e) {
            log.error("Failed to publish message to Kafka", e);
        }
    }
}
