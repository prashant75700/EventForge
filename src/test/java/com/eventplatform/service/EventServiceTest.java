package com.eventplatform.service;

import com.eventplatform.dto.CreateEventRequest;
import com.eventplatform.dto.EventResponse;
import com.eventplatform.entity.Event;
import com.eventplatform.entity.EventStatus;
import com.eventplatform.entity.Organization;
import com.eventplatform.repository.EventRepository;
import com.eventplatform.repository.OrganizationRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class EventServiceTest {

    @Mock
    private EventRepository eventRepository;

    @Mock
    private OrganizationRepository organizationRepository;

    @InjectMocks
    private EventService eventService;

    private Organization organization;

    @BeforeEach
    void setUp() {
        organization = new Organization();
        organization.setId(10L);
        organization.setName("Heritage Events");
    }

    @Test
    void createEvent_persistsUppercaseCategory() {
        CreateEventRequest request = validRequest();
        request.setCategory("concert");

        when(organizationRepository.findById(10L)).thenReturn(Optional.of(organization));
        when(eventRepository.save(any(Event.class))).thenAnswer(inv -> {
            Event ev = inv.getArgument(0);
            ev.setId(101L);
            return ev;
        });

        EventResponse response = eventService.createEvent(10L, request);

        assertEquals(101L, response.getId());
        assertEquals("CONCERT", response.getCategory());
    }

    @Test
    void createEvent_defaultsNullCategoryToEvent() {
        CreateEventRequest request = validRequest();
        request.setCategory(null);

        when(organizationRepository.findById(10L)).thenReturn(Optional.of(organization));
        when(eventRepository.save(any(Event.class))).thenAnswer(inv -> inv.getArgument(0));

        EventResponse response = eventService.createEvent(10L, request);

        assertEquals("EVENT", response.getCategory());
    }

    @Test
    void createEvent_rejectsPastDate() {
        CreateEventRequest request = validRequest();
        request.setEventDate(LocalDateTime.now().minusDays(1));

        when(organizationRepository.findById(10L)).thenReturn(Optional.of(organization));

        assertThrows(IllegalArgumentException.class, () -> eventService.createEvent(10L, request));
    }

    @Test
    void createEvent_rejectsYearAbove2099() {
        CreateEventRequest request = validRequest();
        request.setEventDate(LocalDateTime.of(20260, 5, 10, 18, 0));

        when(organizationRepository.findById(10L)).thenReturn(Optional.of(organization));

        assertThrows(IllegalArgumentException.class, () -> eventService.createEvent(10L, request));
    }

    @Test
    void eventResponseFrom_defaultsLegacyNullCategory() {
        Event legacyEvent = new Event();
        legacyEvent.setId(55L);
        legacyEvent.setTitle("Legacy Summit");
        legacyEvent.setVenue("Town Hall");
        legacyEvent.setEventDate(LocalDateTime.now().plusDays(10));
        legacyEvent.setTicketPrice(new BigDecimal("299.00"));
        legacyEvent.setTotalSeats(50);
        legacyEvent.setAvailableSeats(50);
        legacyEvent.setStatus(EventStatus.PUBLISHED);
        legacyEvent.setCategory(null);
        legacyEvent.setOrganization(organization);

        EventResponse response = EventResponse.from(legacyEvent);

        assertEquals("EVENT", response.getCategory());
    }

    private CreateEventRequest validRequest() {
        CreateEventRequest request = new CreateEventRequest();
        request.setTitle("Spring Jazz Night");
        request.setDescription("Live quartet performance");
        request.setVenue("Courtyard Stage");
        request.setEventDate(LocalDateTime.now().plusDays(7));
        request.setTicketPrice(new BigDecimal("499.00"));
        request.setTotalSeats(120);
        request.setStatus(EventStatus.PUBLISHED);
        return request;
    }
}
