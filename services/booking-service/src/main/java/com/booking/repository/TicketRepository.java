package com.booking.repository;

import com.booking.model.Ticket;
import com.booking.model.TicketStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;

@Repository
public interface TicketRepository extends JpaRepository<Ticket, Long> {

    List<Ticket> findByBookingBookingId(Long bookingId);

    boolean existsByFlightInstanceFlightInstanceIdAndSeatSeatIdAndTicketStatusIn(
            Long flightInstanceId,
            Long seatId,
            Collection<TicketStatus> ticketStatuses
    );
}