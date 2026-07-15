package com.notification.service;

import com.notification.dto.BookingNotificationMessage;
import com.notification.dto.PaymentEvent;
import com.notification.model.Notification;
import com.notification.model.NotificationStatus;
import com.notification.model.NotificationType;
import com.notification.repository.NotificationRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class NotificationService {

    private final NotificationRepository notificationRepository;
    private final EmailService emailService;

    @KafkaListener(topics = "booking.notifications", groupId = "notification-service")
    public void handleBookingNotification(BookingNotificationMessage message) {
        log.info("Received booking notification: {}", message);

        try {
            NotificationType type = NotificationType.valueOf(message.getNotificationType());

            Notification notification = Notification.builder()
                    .userId(message.getUserId())
                    .bookingId(message.getBookingId())
                    .notificationType(type)
                    .channel("EMAIL")
                    .recipient("user@example.com") // TODO: Get actual user email
                    .subject(message.getTitle())
                    .message(message.getMessage())
                    .status(NotificationStatus.PENDING)
                    .build();

            notification = notificationRepository.save(notification);

            // Send email
            emailService.sendEmail(
                    notification.getRecipient(),
                    notification.getSubject(),
                    notification.getMessage()
            );

            notification.setStatus(NotificationStatus.SENT);
            notificationRepository.save(notification);

            log.info("Notification sent successfully: {}", notification.getNotificationId());

        } catch (Exception e) {
            log.error("Failed to process booking notification", e);
        }
    }

    @KafkaListener(topics = "payment.events", groupId = "notification-service")
    public void handlePaymentEvent(PaymentEvent event) {
        log.info("Received payment event: {}", event);

        try {
            NotificationType type = NotificationType.valueOf(event.getEventType());

            Notification notification = Notification.builder()
                    .userId(event.getUserId())
                    .bookingId(Long.parseLong(event.getBookingReference()))
                    .paymentId(event.getPaymentId())
                    .notificationType(type)
                    .channel("EMAIL")
                    .recipient("user@example.com") // TODO: Get actual user email
                    .subject("Payment " + event.getEventType())
                    .message(String.format("Payment %s for booking %s", event.getStatus(), event.getBookingReference()))
                    .status(NotificationStatus.PENDING)
                    .build();

            notification = notificationRepository.save(notification);

            // Send email
            emailService.sendEmail(
                    notification.getRecipient(),
                    notification.getSubject(),
                    notification.getMessage()
            );

            notification.setStatus(NotificationStatus.SENT);
            notificationRepository.save(notification);

            log.info("Payment notification sent successfully: {}", notification.getNotificationId());

        } catch (Exception e) {
            log.error("Failed to process payment event", e);
        }
    }
}
