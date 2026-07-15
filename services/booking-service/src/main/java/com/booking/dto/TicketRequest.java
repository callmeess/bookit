package com.booking.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class TicketRequest {
    private PassengerRequest passenger;
    private Long seatId;
    private String travelClass;
    private BigDecimal price;
}