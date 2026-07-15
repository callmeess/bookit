package com.booking.dto;

import com.booking.model.TicketStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class TicketResponse {
    private Long ticketId;
    private String ticketNumber;
    private Long bookingId;
    private PassengerResponse passenger;
    private Long flightInstanceId;
    private Long seatId;
    private String seatNumber;
    private String travelClass;
    private TicketStatus ticketStatus;
    private BigDecimal price;
}