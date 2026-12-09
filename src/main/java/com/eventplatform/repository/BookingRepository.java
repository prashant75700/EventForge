package com.eventplatform.repository;

import com.eventplatform.entity.Booking;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/**
 * Spring Data JPA repository for {@link Booking} entities.
 */
@Repository
public interface BookingRepository extends JpaRepository<Booking, Long> {

    List<Booking> findByEventId(Long eventId);

    Optional<Booking> findByBookingCode(String bookingCode);

    List<Booking> findByAttendeeEmailIgnoreCase(String attendeeEmail);

    boolean existsByBookingCode(String bookingCode);

    @Query("SELECT b FROM Booking b JOIN FETCH b.event WHERE b.event.id = :eventId ORDER BY b.bookedAt DESC")
    List<Booking> findAllByEventIdWithEvent(@Param("eventId") Long eventId);

    @Query("SELECT b FROM Booking b JOIN FETCH b.event WHERE b.bookingCode = :bookingCode")
    Optional<Booking> findByBookingCodeWithEvent(@Param("bookingCode") String bookingCode);
}
