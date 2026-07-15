package com.booking.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class PassengerRequest {
    private String firstName;
    private String lastName;
    private String passportNumber;
    private String nationality;
    private LocalDate birthDate;
}