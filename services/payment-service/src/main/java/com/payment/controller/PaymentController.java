package com.payment.controller;

import com.payment.dto.PaymentEvent;
import com.payment.model.Payment;
import com.payment.service.PaymentService;
import com.stripe.exception.StripeException;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.Map;

@Slf4j
@RestController
@RequestMapping("/api/payments")
@RequiredArgsConstructor
@Tag(name = "Payments", description = "Payment processing endpoints")
public class PaymentController {

    private final PaymentService paymentService;

    @PostMapping
    @Operation(summary = "Create a new payment")
    public ResponseEntity<Payment> createPayment(@RequestBody CreatePaymentRequest request) {
        log.info("REST request to create payment for booking: {}", request.getBookingReference());
        Payment payment = paymentService.createPayment(
                request.getBookingReference(),
                request.getUserId(),
                request.getAmount(),
                request.getCurrency(),
                request.getPaymentMethod()
        );
        return ResponseEntity.status(HttpStatus.CREATED).body(payment);
    }

    @PostMapping("/{paymentId}/process")
    @Operation(summary = "Process a pending payment")
    public ResponseEntity<Payment> processPayment(@PathVariable Long paymentId) throws StripeException {
        log.info("REST request to process payment: {}", paymentId);
        Payment payment = paymentService.processPayment(paymentId);
        return ResponseEntity.ok(payment);
    }

    @PostMapping("/{paymentId}/refund")
    @Operation(summary = "Refund a payment")
    public ResponseEntity<Payment> refundPayment(
            @PathVariable Long paymentId,
            @RequestBody RefundRequest request) throws StripeException {
        log.info("REST request to refund payment: {} amount: {}", paymentId, request.getAmount());
        Payment payment = paymentService.refundPayment(paymentId, request.getAmount());
        return ResponseEntity.ok(payment);
    }

    @GetMapping("/booking/{bookingReference}")
    @Operation(summary = "Get payment by booking reference")
    public ResponseEntity<Payment> getPaymentByBooking(@PathVariable String bookingReference) {
        log.info("REST request to get payment for booking: {}", bookingReference);
        Payment payment = paymentService.getPaymentByBookingReference(bookingReference);
        return ResponseEntity.ok(payment);
    }

    @PostMapping("/webhook")
    @Operation(summary = "Stripe webhook handler")
    public ResponseEntity<String> handleWebhook(@RequestBody String payload, @RequestHeader("Stripe-Signature") String sigHeader) {
        log.info("Received Stripe webhook");
        // TODO: Implement Stripe webhook signature verification
        return ResponseEntity.ok("Webhook received");
    }

    public record CreatePaymentRequest(
            String bookingReference,
            Long userId,
            BigDecimal amount,
            String currency,
            String paymentMethod
    ) {}

    public record RefundRequest(
            BigDecimal amount
    ) {}
}
