package com.booking.service;

import com.booking.dto.BookingRequest;
import com.booking.dto.BookingResponse;
import com.booking.dto.NotificationMessage;
import com.booking.dto.PassengerRequest;
import com.booking.dto.PassengerResponse;
import com.booking.dto.PaymentRequest;
import com.booking.dto.PaymentResponse;
import com.booking.dto.TicketRequest;
import com.booking.dto.TicketResponse;
import com.booking.exception.AvailabilityException;
import com.booking.exception.ResourceNotFoundException;
import com.booking.model.Booking;
import com.booking.model.BookingPassenger;
import com.booking.model.BookingStatus;
import com.booking.model.FlightInstance;
import com.booking.model.Passenger;
import com.booking.model.Payment;
import com.booking.model.PaymentStatus;
import com.booking.model.Seat;
import com.booking.model.Ticket;
import com.booking.model.TicketStatus;
import com.booking.repository.BookingRepository;
import com.booking.repository.FlightInstanceRepository;
import com.booking.repository.PassengerRepository;
import com.booking.repository.PaymentRepository;
import com.booking.repository.SeatRepository;
import com.booking.repository.TicketRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class BookingService {

    private final BookingRepository bookingRepository;
    private final FlightInstanceRepository flightInstanceRepository;
    private final SeatRepository seatRepository;
    private final PassengerRepository passengerRepository;
    private final TicketRepository ticketRepository;
    private final PaymentRepository paymentRepository;
    private final NotificationProducer notificationProducer;

    @Transactional
    public BookingResponse createBooking(BookingRequest request) {
        log.info("Starting booking creation for user: {}", request.getUserId());

        if (request.getUserId() == null) {
            throw new IllegalArgumentException("User id is required");
        }
        if (request.getFlightInstanceId() == null) {
            throw new IllegalArgumentException("Flight instance id is required");
        }
        if (request.getTickets() == null || request.getTickets().isEmpty()) {
            throw new IllegalArgumentException("Booking must contain at least one ticket");
        }

        FlightInstance flightInstance = flightInstanceRepository.findById(request.getFlightInstanceId())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Flight instance not found with id: " + request.getFlightInstanceId()));

        if (flightInstance.getStatus() != null && "CANCELLED".equalsIgnoreCase(flightInstance.getStatus())) {
            throw new IllegalStateException("Flight instance is cancelled and cannot be booked");
        }

        bookingRepository.acquireAdvisoryLock("flight-instance:" + flightInstance.getFlightInstanceId());

        Booking booking = Booking.builder()
                .userId(request.getUserId())
                .status(BookingStatus.PENDING)
                .build();

        BigDecimal totalPrice = BigDecimal.ZERO;
        Set<String> seenPassportNumbers = new HashSet<>();

        for (TicketRequest ticketRequest : request.getTickets()) {
            validateTicketRequest(ticketRequest);

            PassengerRequest passengerRequest = ticketRequest.getPassenger();
            if (!seenPassportNumbers.add(passengerRequest.getPassportNumber())) {
                throw new IllegalArgumentException("Duplicate passenger passport number in booking request: "
                        + passengerRequest.getPassportNumber());
            }

            Seat seat = null;
            if (ticketRequest.getSeatId() != null) {
                bookingRepository.acquireAdvisoryLock("flight-instance:" + flightInstance.getFlightInstanceId()
                        + ":seat:" + ticketRequest.getSeatId());
                seat = seatRepository.findById(ticketRequest.getSeatId())
                        .orElseThrow(() -> new ResourceNotFoundException(
                                "Seat not found with id: " + ticketRequest.getSeatId()));

                if (seat.getAircraft() == null || flightInstance.getAircraft() == null ||
                        !seat.getAircraft().getAircraftId().equals(flightInstance.getAircraft().getAircraftId())) {
                    throw new IllegalArgumentException("Seat " + seat.getSeatNumber()
                            + " does not belong to the aircraft assigned to this flight instance");
                }

                checkSeatAvailability(flightInstance.getFlightInstanceId(), seat.getSeatId());
            }

            Passenger passenger = findOrCreatePassenger(passengerRequest);
            booking.addPassenger(passenger);

            Ticket ticket = Ticket.builder()
                    .passenger(passenger)
                    .flightInstance(flightInstance)
                    .seat(seat)
                    .travelClass(ticketRequest.getTravelClass())
                    .ticketStatus(TicketStatus.PENDING)
                    .price(ticketRequest.getPrice())
                    .build();

            booking.addTicket(ticket);
            totalPrice = totalPrice.add(ticketRequest.getPrice());
        }

        booking.setTotalPrice(totalPrice);
        Booking savedBooking = bookingRepository.save(booking);

        log.info("Booking created successfully with ID: {} and reference: {}", savedBooking.getBookingId(),
                savedBooking.getBookingReference());

        NotificationMessage notification = NotificationMessage.builder()
                .userId(savedBooking.getUserId())
                .bookingId(savedBooking.getBookingId())
                .notificationType("BOOKING_CREATED")
                .title("Booking Pending Confirmation")
                .message("Your booking reference " + savedBooking.getBookingReference()
                        + " has been created and is pending payment.")
                .build();
        notificationProducer.sendBookingNotification(notification);

        return mapToBookingResponse(savedBooking);
    }

    @Transactional
    public PaymentResponse payAndConfirmBooking(UUID bookingReference, PaymentRequest request) {
        log.info("Processing payment for booking reference: {}", bookingReference);

        Booking booking = bookingRepository.findByBookingReference(bookingReference)
                .orElseThrow(
                        () -> new ResourceNotFoundException("Booking not found with reference: " + bookingReference));

        if (booking.getStatus() != BookingStatus.PENDING) {
            throw new IllegalStateException("Booking is not in PENDING state. Current status: " + booking.getStatus());
        }

        if (request.getAmount().compareTo(booking.getTotalPrice()) != 0) {
            throw new IllegalArgumentException(String.format("Payment amount %s does not match booking total price %s",
                    request.getAmount(), booking.getTotalPrice()));
        }

        Payment payment = Payment.builder()
                .booking(booking)
                .amount(request.getAmount())
                .paymentMethod(request.getPaymentMethod())
                .paymentStatus(PaymentStatus.COMPLETED)
                .transactionReference(request.getTransactionReference())
                .build();

        Payment savedPayment = paymentRepository.save(payment);

        booking.getTickets().forEach(ticket -> ticket.setTicketStatus(TicketStatus.ISSUED));
        booking.setStatus(BookingStatus.CONFIRMED);
        bookingRepository.save(booking);

        log.info("Booking reference: {} has been confirmed.", bookingReference);

        NotificationMessage notification = NotificationMessage.builder()
                .userId(booking.getUserId())
                .bookingId(booking.getBookingId())
                .notificationType("BOOKING_CONFIRMED")
                .title("Booking Confirmed!")
                .message("Your payment was successful. Your booking reference " + booking.getBookingReference()
                        + " is now confirmed.")
                .build();
        notificationProducer.sendBookingNotification(notification);

        return mapToPaymentResponse(savedPayment);
    }

    @Transactional
    public BookingResponse cancelBooking(UUID bookingReference) {
        log.info("Cancelling booking reference: {}", bookingReference);

        Booking booking = bookingRepository.findByBookingReference(bookingReference)
                .orElseThrow(
                        () -> new ResourceNotFoundException("Booking not found with reference: " + bookingReference));

        if (booking.getStatus() == BookingStatus.CANCELLED) {
            throw new IllegalStateException("Booking is already CANCELLED");
        }

        booking.getTickets().forEach(ticket -> ticket.setTicketStatus(TicketStatus.CANCELLED));
        booking.setStatus(BookingStatus.CANCELLED);
        Booking savedBooking = bookingRepository.save(booking);

        log.info("Booking reference: {} cancelled successfully.", bookingReference);

        NotificationMessage notification = NotificationMessage.builder()
                .userId(booking.getUserId())
                .bookingId(booking.getBookingId())
                .notificationType("BOOKING_CANCELLED")
                .title("Booking Cancelled")
                .message("Your booking reference " + booking.getBookingReference() + " has been cancelled.")
                .build();
        notificationProducer.sendBookingNotification(notification);

        return mapToBookingResponse(savedBooking);
    }

    @Transactional(readOnly = true)
    public BookingResponse getBookingByReference(UUID bookingReference) {
        Booking booking = bookingRepository.findByBookingReference(bookingReference)
                .orElseThrow(
                        () -> new ResourceNotFoundException("Booking not found with reference: " + bookingReference));
        return mapToBookingResponse(booking);
    }

    @Transactional(readOnly = true)
    public List<BookingResponse> getBookingsByUserId(Long userId) {
        return bookingRepository.findByUserId(userId).stream()
                .map(this::mapToBookingResponse)
                .collect(Collectors.toList());
    }

    private void validateTicketRequest(TicketRequest ticketRequest) {
        if (ticketRequest == null) {
            throw new IllegalArgumentException("Ticket details are required");
        }
        if (ticketRequest.getPassenger() == null) {
            throw new IllegalArgumentException("Passenger details are required for each ticket");
        }
        if (ticketRequest.getPassenger().getPassportNumber() == null
                || ticketRequest.getPassenger().getPassportNumber().isBlank()) {
            throw new IllegalArgumentException("Passenger passport number is required");
        }
        if (ticketRequest.getTravelClass() == null || ticketRequest.getTravelClass().isBlank()) {
            throw new IllegalArgumentException("Travel class is required");
        }
        if (ticketRequest.getPrice() == null) {
            throw new IllegalArgumentException("Ticket price is required");
        }
        if (ticketRequest.getPrice().compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("Ticket price cannot be negative");
        }
    }

    private Passenger findOrCreatePassenger(PassengerRequest request) {
        return passengerRepository.findByPassportNumber(request.getPassportNumber())
                .orElseGet(() -> passengerRepository.save(Passenger.builder()
                        .firstName(request.getFirstName())
                        .lastName(request.getLastName())
                        .passportNumber(request.getPassportNumber())
                        .nationality(request.getNationality())
                        .birthDate(request.getBirthDate())
                        .build()));
    }

    private void checkSeatAvailability(Long flightInstanceId, Long seatId) {
        List<TicketStatus> activeStatuses = List.of(TicketStatus.PENDING, TicketStatus.ISSUED);
        boolean occupied = ticketRepository.existsByFlightInstanceFlightInstanceIdAndSeatSeatIdAndTicketStatusIn(
                flightInstanceId,
                seatId,
                activeStatuses);

        if (occupied) {
            throw new AvailabilityException(
                    String.format("Seat %d is already reserved for flight instance %d", seatId, flightInstanceId));
        }
    }

    private BookingResponse mapToBookingResponse(Booking booking) {
        List<PassengerResponse> passengerResponses = booking.getBookingPassengers().stream()
                .map(BookingPassenger::getPassenger)
                .map(this::mapToPassengerResponse)
                .collect(Collectors.toList());

        List<TicketResponse> ticketResponses = booking.getTickets().stream()
                .map(ticket -> TicketResponse.builder()
                        .ticketId(ticket.getTicketId())
                        .ticketNumber(ticket.getTicketNumber())
                        .bookingId(booking.getBookingId())
                        .passenger(mapToPassengerResponse(ticket.getPassenger()))
                        .flightInstanceId(ticket.getFlightInstance().getFlightInstanceId())
                        .seatId(ticket.getSeat() != null ? ticket.getSeat().getSeatId() : null)
                        .seatNumber(ticket.getSeat() != null ? ticket.getSeat().getSeatNumber() : null)
                        .travelClass(ticket.getTravelClass())
                        .ticketStatus(ticket.getTicketStatus())
                        .price(ticket.getPrice())
                        .build())
                .collect(Collectors.toList());

        return BookingResponse.builder()
                .bookingId(booking.getBookingId())
                .bookingReference(booking.getBookingReference())
                .userId(booking.getUserId())
                .status(booking.getStatus())
                .totalPrice(booking.getTotalPrice())
                .createdAt(booking.getCreatedAt())
                .updatedAt(booking.getUpdatedAt())
                .passengers(passengerResponses)
                .tickets(ticketResponses)
                .build();
    }

    private PassengerResponse mapToPassengerResponse(Passenger passenger) {
        return PassengerResponse.builder()
                .passengerId(passenger.getPassengerId())
                .firstName(passenger.getFirstName())
                .lastName(passenger.getLastName())
                .passportNumber(passenger.getPassportNumber())
                .nationality(passenger.getNationality())
                .birthDate(passenger.getBirthDate())
                .build();
    }

    private PaymentResponse mapToPaymentResponse(Payment payment) {
        return PaymentResponse.builder()
                .paymentId(payment.getPaymentId())
                .bookingId(payment.getBooking().getBookingId())
                .amount(payment.getAmount())
                .paymentMethod(payment.getPaymentMethod())
                .paymentStatus(payment.getPaymentStatus())
                .transactionReference(payment.getTransactionReference())
                .createdAt(payment.getCreatedAt())
                .build();
    }
}
