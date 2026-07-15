package com.booking.controller;

import com.booking.dto.BookingRequest;
import com.booking.dto.BookingResponse;
import com.booking.dto.PaymentRequest;
import com.booking.dto.PaymentResponse;
import com.booking.service.BookingService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@Slf4j
@RestController
@RequestMapping("/api/bookings")
@RequiredArgsConstructor
public class BookingController {

    private final BookingService bookingService;

    @PostMapping
    public ResponseEntity<BookingResponse> createBooking(@RequestBody BookingRequest request) {
        log.info("REST request to create booking: {}", request);
        BookingResponse response = bookingService.createBooking(request);
        return new ResponseEntity<>(response, HttpStatus.CREATED);
    }

    @PostMapping("/{reference}/confirm")
    public ResponseEntity<PaymentResponse> confirmBooking(
            @PathVariable UUID reference,
            @RequestBody PaymentRequest request) {
        log.info("REST request to confirm booking: {}", reference);
        PaymentResponse response = bookingService.payAndConfirmBooking(reference, request);
        return ResponseEntity.ok(response);
    }

    @PostMapping("/{reference}/cancel")
    public ResponseEntity<BookingResponse> cancelBooking(@PathVariable UUID reference) {
        log.info("REST request to cancel booking: {}", reference);
        BookingResponse response = bookingService.cancelBooking(reference);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/{reference}")
    public ResponseEntity<BookingResponse> getBookingByReference(@PathVariable UUID reference) {
        log.info("REST request to get booking: {}", reference);
        BookingResponse response = bookingService.getBookingByReference(reference);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/user/{userId}")
    public ResponseEntity<List<BookingResponse>> getBookingsByUserId(@PathVariable Long userId) {
        log.info("REST request to get bookings for user: {}", userId);
        List<BookingResponse> responses = bookingService.getBookingsByUserId(userId);
        return ResponseEntity.ok(responses);
    }
}
