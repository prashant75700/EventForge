package com.eventplatform.service;

import com.eventplatform.dto.BookingResponse;
import com.eventplatform.dto.CreateBookingRequest;
import com.eventplatform.entity.Booking;
import com.eventplatform.entity.BookingStatus;
import com.eventplatform.entity.Event;
import com.eventplatform.entity.EventStatus;
import com.eventplatform.entity.Organization;
import com.eventplatform.exception.ResourceNotFoundException;
import com.eventplatform.repository.BookingRepository;
import com.eventplatform.repository.EventRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.client.RestClientException;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class BookingServiceTest {

    @Mock
    private BookingRepository bookingRepository;

    @Mock
    private EventRepository eventRepository;

    private BookingService bookingService;
    private List<Map<String, Object>> brevoPayloads;
    private AtomicReference<RuntimeException> brevoError;

    private Organization organization;
    private Event publishedEvent;

    @BeforeEach
    void setUp() {
        brevoPayloads = new ArrayList<>();
        brevoError = new AtomicReference<>();
        bookingService = new BookingService(
                bookingRepository,
                eventRepository,
                "test-brevo-key",
                "tickets@eventforge.test",
                "EventForge") {
            @Override
            void postToBrevo(Map<String, Object> payload) {
                RuntimeException ex = brevoError.get();
                if (ex != null) {
                    throw ex;
                }
                brevoPayloads.add(payload);
            }
        };

        organization = new Organization();
        organization.setId(10L);
        organization.setName("TechConf Org");

        publishedEvent = new Event();
        publishedEvent.setId(1L);
        publishedEvent.setTitle("Spring Boot Summit");
        publishedEvent.setVenue("Main Hall");
        publishedEvent.setEventDate(LocalDateTime.now().plusDays(14));
        publishedEvent.setTicketPrice(new BigDecimal("49.50"));
        publishedEvent.setTotalSeats(100);
        publishedEvent.setAvailableSeats(20);
        publishedEvent.setStatus(EventStatus.PUBLISHED);
        publishedEvent.setOrganization(organization);
    }

    @Test
    void createBooking_deductsSeatsAndReturnsConfirmedBooking() {
        CreateBookingRequest request = new CreateBookingRequest();
        request.setEventId(1L);
        request.setAttendeeName("Jane Doe");
        request.setAttendeeEmail("jane@example.com");
        request.setAttendeePhone("555-0199");
        request.setSeatCount(3);

        when(eventRepository.findById(1L)).thenReturn(Optional.of(publishedEvent));
        when(bookingRepository.existsByBookingCode(anyString())).thenReturn(false);
        when(eventRepository.save(any(Event.class))).thenAnswer(inv -> inv.getArgument(0));
        when(bookingRepository.save(any(Booking.class))).thenAnswer(inv -> {
            Booking b = inv.getArgument(0);
            b.setId(99L);
            return b;
        });

        BookingResponse response = bookingService.createBooking(request);

        assertEquals(99L, response.getId());
        assertNotNull(response.getBookingCode());
        assertTrue(response.getBookingCode().matches("^EVT-[0-9A-F]{6}$"));
        assertEquals(3, response.getSeatCount());
        assertEquals(new BigDecimal("148.50"), response.getTotalAmount());
        assertEquals(BookingStatus.CONFIRMED, response.getStatus());
        assertEquals(17, publishedEvent.getAvailableSeats());
        verify(eventRepository).save(publishedEvent);
        verify(bookingRepository).save(any(Booking.class));
        assertEquals(1, brevoPayloads.size());
        String json = brevoPayloads.get(0).toString();
        assertTrue(json.contains("jane@example.com"));
        assertTrue(json.contains(response.getBookingCode()));
    }

    @Test
    void createBooking_doesNotRollbackWhenEmailFails() {
        CreateBookingRequest request = new CreateBookingRequest();
        request.setEventId(1L);
        request.setAttendeeName("Jane Doe");
        request.setAttendeeEmail("jane@example.com");
        request.setSeatCount(1);

        when(eventRepository.findById(1L)).thenReturn(Optional.of(publishedEvent));
        when(bookingRepository.existsByBookingCode(anyString())).thenReturn(false);
        when(eventRepository.save(any(Event.class))).thenAnswer(inv -> inv.getArgument(0));
        when(bookingRepository.save(any(Booking.class))).thenAnswer(inv -> {
            Booking b = inv.getArgument(0);
            b.setId(100L);
            return b;
        });
        brevoError.set(new RestClientException("Brevo API down"));

        BookingResponse response = bookingService.createBooking(request);

        assertEquals(100L, response.getId());
        assertEquals(BookingStatus.CONFIRMED, response.getStatus());
    }

    @Test
    void createBooking_throwsBadRequestWhenEventNotPublished() {
        publishedEvent.setStatus(EventStatus.DRAFT);
        CreateBookingRequest request = new CreateBookingRequest();
        request.setEventId(1L);
        request.setAttendeeName("Jane Doe");
        request.setAttendeeEmail("jane@example.com");
        request.setSeatCount(1);

        when(eventRepository.findById(1L)).thenReturn(Optional.of(publishedEvent));

        assertThrows(IllegalArgumentException.class, () -> bookingService.createBooking(request));
    }

    @Test
    void createBooking_throwsBadRequestWhenSoldOutOrInsufficientSeats() {
        publishedEvent.setAvailableSeats(2);
        CreateBookingRequest request = new CreateBookingRequest();
        request.setEventId(1L);
        request.setAttendeeName("Jane Doe");
        request.setAttendeeEmail("jane@example.com");
        request.setSeatCount(5);

        when(eventRepository.findById(1L)).thenReturn(Optional.of(publishedEvent));

        assertThrows(IllegalArgumentException.class, () -> bookingService.createBooking(request));
    }

    @Test
    void getBookingByCode_returnsBookingWhenFoundAndThrowsWhenMissing() {
        Booking booking = new Booking();
        booking.setId(5L);
        booking.setBookingCode("EVT-8F3A21");
        booking.setAttendeeName("Jane Doe");
        booking.setAttendeeEmail("jane@example.com");
        booking.setSeatCount(2);
        booking.setTotalAmount(new BigDecimal("99.00"));
        booking.setStatus(BookingStatus.CONFIRMED);
        booking.setBookedAt(LocalDateTime.now());
        booking.setEvent(publishedEvent);

        when(bookingRepository.findByBookingCodeWithEvent("EVT-8F3A21")).thenReturn(Optional.of(booking));
        when(bookingRepository.findByBookingCodeWithEvent("EVT-000000")).thenReturn(Optional.empty());

        BookingResponse found = bookingService.getBookingByCode("evt-8f3a21");
        assertEquals("EVT-8F3A21", found.getBookingCode());

        assertThrows(ResourceNotFoundException.class, () -> bookingService.getBookingByCode("EVT-000000"));
    }

    @Test
    void getBookingsForEvent_verifiesOrganizationOwnership() {
        when(eventRepository.findByIdWithOrganization(1L)).thenReturn(Optional.of(publishedEvent));
        when(bookingRepository.findAllByEventIdWithEvent(1L)).thenReturn(List.of());

        List<BookingResponse> ownBookings = bookingService.getBookingsForEvent(10L, 1L);
        assertTrue(ownBookings.isEmpty());

        assertThrows(AccessDeniedException.class, () -> bookingService.getBookingsForEvent(999L, 1L));
    }
}
