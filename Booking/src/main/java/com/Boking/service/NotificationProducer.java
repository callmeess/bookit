package com.Boking.service;

import com.Boking.config.RabbitMQConfig;
import com.Boking.dto.NotificationMessage;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class NotificationProducer {

    private final RabbitTemplate rabbitTemplate;

    /**
     * Publishes a booking notification event to RabbitMQ.
     */
    public void sendBookingNotification(NotificationMessage message) {
        log.info("Publishing notification to RabbitMQ exchange [{}]: {}", RabbitMQConfig.BOOKING_EXCHANGE, message);
        try {
            rabbitTemplate.convertAndSend(
                    RabbitMQConfig.BOOKING_EXCHANGE,
                    RabbitMQConfig.NOTIFICATION_ROUTING_KEY,
                    message
            );
        } catch (Exception e) {
            log.error("Failed to publish message to RabbitMQ", e);
        }
    }
}
