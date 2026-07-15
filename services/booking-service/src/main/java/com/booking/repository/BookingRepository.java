package com.booking.repository;

import com.booking.model.Booking;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface BookingRepository extends JpaRepository<Booking, Long> {

    @EntityGraph(attributePaths = {"bookingPassengers", "bookingPassengers.passenger", "tickets", "tickets.passenger", "tickets.flightInstance", "tickets.seat"})
    Optional<Booking> findByBookingReference(UUID bookingReference);

    @EntityGraph(attributePaths = {"bookingPassengers", "bookingPassengers.passenger", "tickets", "tickets.passenger", "tickets.flightInstance", "tickets.seat"})
    List<Booking> findByUserId(Long userId);

    /**
     * PostgreSQL Transaction-level Advisory Lock.
     * Locks the given key for the duration of the current transaction.
     * Blocks other threads/instances attempting to acquire the lock for the same key.
     */
    @Query(value = "SELECT pg_advisory_xact_lock(hashtext(:lockKey))", nativeQuery = true)
    void acquireAdvisoryLock(@Param("lockKey") String lockKey);
}
