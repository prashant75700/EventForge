package com.eventplatform.service;

import com.eventplatform.dto.BookingResponse;
import com.eventplatform.dto.CreateBookingRequest;
import com.eventplatform.entity.Booking;
import com.eventplatform.entity.BookingStatus;
import com.eventplatform.entity.Event;
import com.eventplatform.entity.EventStatus;
import com.eventplatform.exception.ResourceNotFoundException;
import com.eventplatform.repository.BookingRepository;
import com.eventplatform.repository.EventRepository;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;

/**
 * Business logic for creating and querying ticket bookings.
 */
@Service
@Transactional
public class BookingService {

    private static final String CODE_PREFIX = "EVT-";
    private static final String HEX_CHARS = "0123456789ABCDEF";
    private static final int CODE_RANDOM_LENGTH = 6;

    private final BookingRepository bookingRepository;
    private final EventRepository eventRepository;
    private final SecureRandom secureRandom = new SecureRandom();

    public BookingService(BookingRepository bookingRepository, EventRepository eventRepository) {
        this.bookingRepository = bookingRepository;
        this.eventRepository = eventRepository;
    }

    public BookingResponse createBooking(CreateBookingRequest request) {
        Event event = eventRepository.findById(request.getEventId())
                .orElseThrow(() -> new ResourceNotFoundException("Event not found with id: " + request.getEventId()));

        if (event.getStatus() != EventStatus.PUBLISHED) {
            throw new IllegalArgumentException("Event is not published and cannot be booked");
        }

        int availableSeats = event.getAvailableSeats() != null ? event.getAvailableSeats() : 0;
        int requestedSeats = request.getSeatCount();
        if (availableSeats < requestedSeats) {
            if (availableSeats <= 0) {
                throw new IllegalArgumentException("Event is sold out");
            }
            throw new IllegalArgumentException(
                    "Not enough seats available. Requested: " + requestedSeats + ", Available: " + availableSeats
            );
        }

        event.setAvailableSeats(availableSeats - requestedSeats);
        eventRepository.save(event);

        BigDecimal totalAmount = event.getTicketPrice().multiply(BigDecimal.valueOf(requestedSeats));

        Booking booking = new Booking();
        booking.setBookingCode(generateUniqueBookingCode());
        booking.setAttendeeName(request.getAttendeeName().trim());
        booking.setAttendeeEmail(request.getAttendeeEmail().trim());
        booking.setAttendeePhone(trimToNull(request.getAttendeePhone()));
        booking.setSeatCount(requestedSeats);
        booking.setTotalAmount(totalAmount);
        booking.setStatus(BookingStatus.CONFIRMED);
        booking.setBookedAt(LocalDateTime.now());
        booking.setEvent(event);

        Booking saved = bookingRepository.save(booking);
        return BookingResponse.from(saved);
    }

    @Transactional(readOnly = true)
    public BookingResponse getBookingByCode(String bookingCode) {
        if (bookingCode == null || bookingCode.isBlank()) {
            throw new IllegalArgumentException("Booking code is required");
        }
        String normalizedCode = bookingCode.trim().toUpperCase(Locale.ROOT);
        Booking booking = bookingRepository.findByBookingCodeWithEvent(normalizedCode)
                .orElseThrow(() -> new ResourceNotFoundException("Booking not found with code: " + bookingCode));
        return BookingResponse.from(booking);
    }

    @Transactional(readOnly = true)
    public List<BookingResponse> getBookingsForEvent(Long organizationId, Long eventId) {
        Event event = eventRepository.findByIdWithOrganization(eventId)
                .orElseThrow(() -> new ResourceNotFoundException("Event not found with id: " + eventId));

        if (!event.getOrganization().getId().equals(organizationId)) {
            throw new AccessDeniedException("You do not have permission to view bookings for this event");
        }

        return bookingRepository.findAllByEventIdWithEvent(eventId)
                .stream()
                .map(BookingResponse::from)
                .toList();
    }

    private String generateUniqueBookingCode() {
        String code;
        do {
            StringBuilder sb = new StringBuilder(CODE_PREFIX.length() + CODE_RANDOM_LENGTH);
            sb.append(CODE_PREFIX);
            for (int i = 0; i < CODE_RANDOM_LENGTH; i++) {
                sb.append(HEX_CHARS.charAt(secureRandom.nextInt(HEX_CHARS.length())));
            }
            code = sb.toString();
        } while (bookingRepository.existsByBookingCode(code));
        return code;
    }

    private static String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
