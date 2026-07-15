package com.booking.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PassengerResponse {
    private Long passengerId;
    private String firstName;
    private String lastName;
    private String passportNumber;
    private String nationality;
    private LocalDate birthDate;
}