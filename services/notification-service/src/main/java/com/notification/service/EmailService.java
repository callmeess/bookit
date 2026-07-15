package com.notification.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class EmailService {

    private final JavaMailSender mailSender;

    @Async
    public void sendEmail(String to, String subject, String body) {
        try {
            SimpleMailMessage message = new SimpleMailMessage();
            message.setTo(to);
            message.setSubject(subject);
            message.setText(body);
            message.setFrom("noreply@bookit.com");

            mailSender.send(message);
            log.info("Email sent to {} with subject: {}", to, subject);
        } catch (Exception e) {
            log.error("Failed to send email to {} with subject: {}", to, subject, e);
            throw e;
        }
    }

    @Async
    public void sendBookingConfirmation(String to, String bookingReference, String message) {
        String subject = "Booking Confirmed - " + bookingReference;
        String body = String.format(
                "Your booking has been confirmed.\n\nBooking Reference: %s\n\n%s\n\nThank you for booking with BookIt!",
                bookingReference, message
        );
        sendEmail(to, subject, body);
    }

    @Async
    public void sendBookingCancellation(String to, String bookingReference, String message) {
        String subject = "Booking Cancelled - " + bookingReference;
        String body = String.format(
                "Your booking has been cancelled.\n\nBooking Reference: %s\n\n%s\n\nIf you have any questions, please contact support.",
                bookingReference, message
        );
        sendEmail(to, subject, body);
    }

    @Async
    public void sendPaymentConfirmation(String to, String bookingReference, String amount) {
        String subject = "Payment Received - " + bookingReference;
        String body = String.format(
                "Your payment has been received.\n\nBooking Reference: %s\nAmount: %s\n\nThank you for your payment!",
                bookingReference, amount
        );
        sendEmail(to, subject, body);
    }
}
