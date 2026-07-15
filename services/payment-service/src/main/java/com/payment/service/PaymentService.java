package com.payment.service;

import com.payment.dto.PaymentEvent;
import com.payment.model.Payment;
import com.payment.model.PaymentStatus;
import com.payment.repository.PaymentRepository;
import com.stripe.exception.StripeException;
import com.stripe.model.PaymentIntent;
import com.stripe.param.PaymentIntentCreateParams;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class PaymentService {

    private final PaymentRepository paymentRepository;
    private final KafkaTemplate<String, Object> kafkaTemplate;

    private static final String PAYMENT_TOPIC = "payment.events";

    @Transactional
    public Payment createPayment(String bookingReference, Long userId, BigDecimal amount, String currency, String paymentMethod) {
        log.info("Creating payment for booking: {} amount: {} {}", bookingReference, amount, currency);

        Payment payment = Payment.builder()
                .bookingReference(bookingReference)
                .userId(userId)
                .amount(amount)
                .currency(currency)
                .status(PaymentStatus.PENDING)
                .paymentMethod(paymentMethod)
                .build();

        Payment savedPayment = paymentRepository.save(payment);
        log.info("Payment created with ID: {}", savedPayment.getPaymentId());

        return savedPayment;
    }

    @Transactional
    public Payment processPayment(Long paymentId) throws StripeException {
        Payment payment = paymentRepository.findById(paymentId)
                .orElseThrow(() -> new RuntimeException("Payment not found: " + paymentId));

        if (payment.getStatus() != PaymentStatus.PENDING) {
            throw new IllegalStateException("Payment is not in PENDING status: " + payment.getStatus());
        }

        payment.setStatus(PaymentStatus.PROCESSING);
        paymentRepository.save(payment);

        try {
            PaymentIntentCreateParams params = PaymentIntentCreateParams.builder()
                    .setAmount(payment.getAmount().movePointRight(2).longValue())
                    .setCurrency(payment.getCurrency())
                    .setPaymentMethod(payment.getPaymentMethod())
                    .setConfirm(true)
                    .setAutomaticPaymentMethods(
                            PaymentIntentCreateParams.AutomaticPaymentMethods.builder()
                                    .setEnabled(true)
                                    .setAllowRedirects(PaymentIntentCreateParams.AutomaticPaymentMethods.AllowRedirects.NEVER)
                                    .build()
                    )
                    .putMetadata("booking_reference", payment.getBookingReference())
                    .putMetadata("payment_id", payment.getPaymentId().toString())
                    .build();

            PaymentIntent paymentIntent = PaymentIntent.create(params);

            payment.setStripePaymentIntentId(paymentIntent.getId());
            payment.setStripeChargeId(paymentIntent.getLatestCharge());
            payment.setStatus(PaymentStatus.COMPLETED);
            paymentRepository.save(payment);

            publishPaymentEvent("PAYMENT_COMPLETED", payment);
            log.info("Payment completed successfully: {}", payment.getPaymentId());

        } catch (StripeException e) {
            payment.setStatus(PaymentStatus.FAILED);
            payment.setFailureReason(e.getMessage());
            paymentRepository.save(payment);

            publishPaymentEvent("PAYMENT_FAILED", payment);
            log.error("Payment failed: {}", payment.getPaymentId(), e);
            throw e;
        }

        return payment;
    }

    @Transactional
    public Payment refundPayment(Long paymentId, BigDecimal refundAmount) throws StripeException {
        Payment payment = paymentRepository.findById(paymentId)
                .orElseThrow(() -> new RuntimeException("Payment not found: " + paymentId));

        if (payment.getStatus() != PaymentStatus.COMPLETED) {
            throw new IllegalStateException("Cannot refund payment in status: " + payment.getStatus());
        }

        if (refundAmount.compareTo(payment.getAmount()) > 0) {
            throw new IllegalArgumentException("Refund amount exceeds payment amount");
        }

        try {
            com.stripe.model.Refund refund = com.stripe.model.Refund.create(
                    com.stripe.param.RefundCreateParams.builder()
                            .setPaymentIntent(payment.getStripePaymentIntentId())
                            .setAmount(refundAmount.movePointRight(2).longValue())
                            .build()
            );

            payment.setRefundedAmount(refundAmount);
            if (refundAmount.compareTo(payment.getAmount()) == 0) {
                payment.setStatus(PaymentStatus.REFUNDED);
            } else {
                payment.setStatus(PaymentStatus.PARTIALLY_REFUNDED);
            }
            paymentRepository.save(payment);

            publishPaymentEvent("PAYMENT_REFUNDED", payment);
            log.info("Payment refunded: {} amount: {}", payment.getPaymentId(), refundAmount);

        } catch (StripeException e) {
            log.error("Refund failed for payment: {}", payment.getPaymentId(), e);
            throw e;
        }

        return payment;
    }

    @Transactional(readOnly = true)
    public Payment getPaymentByBookingReference(String bookingReference) {
        return paymentRepository.findByBookingReference(bookingReference)
                .orElseThrow(() -> new RuntimeException("Payment not found for booking: " + bookingReference));
    }

    private void publishPaymentEvent(String eventType, Payment payment) {
        try {
            PaymentEvent event = PaymentEvent.builder()
                    .eventType(eventType)
                    .paymentId(payment.getPaymentId())
                    .bookingReference(payment.getBookingReference())
                    .userId(payment.getUserId())
                    .amount(payment.getAmount())
                    .currency(payment.getCurrency())
                    .status(payment.getStatus().name())
                    .paymentMethod(payment.getPaymentMethod())
                    .stripePaymentIntentId(payment.getStripePaymentIntentId())
                    .timestamp(LocalDateTime.now())
                    .build();

            kafkaTemplate.send(PAYMENT_TOPIC, payment.getBookingReference(), event);
            log.info("Published payment event: {} for payment: {}", eventType, payment.getPaymentId());
        } catch (Exception e) {
            log.error("Failed to publish payment event", e);
        }
    }
}
