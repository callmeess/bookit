package com.booking.repository;

import com.booking.model.FlightInstance;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface FlightInstanceRepository extends JpaRepository<FlightInstance, Long> {
    List<FlightInstance> findByFlightFlightId(Long flightId);
}