package com.eventplatform.service;

import com.eventplatform.dto.CreateEventRequest;
import com.eventplatform.dto.EventResponse;
import com.eventplatform.dto.UpdateEventRequest;
import com.eventplatform.entity.Event;
import com.eventplatform.entity.EventStatus;
import com.eventplatform.entity.Organization;
import com.eventplatform.exception.ResourceNotFoundException;
import com.eventplatform.repository.EventRepository;
import com.eventplatform.repository.OrganizationRepository;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Business logic for creating, querying, updating, and deleting events.
 */
@Service
public class EventService {

    private static final Set<String> ALLOWED_CATEGORIES = Set.of(
            "TECH", "CONCERT", "WORKSHOP", "CULTURAL", "BUSINESS", "EVENT"
    );

    private final EventRepository eventRepository;
    private final OrganizationRepository organizationRepository;

    public EventService(EventRepository eventRepository, OrganizationRepository organizationRepository) {
        this.eventRepository = eventRepository;
        this.organizationRepository = organizationRepository;
    }

    @Transactional(readOnly = true)
    public List<EventResponse> getPublishedEvents() {
        return eventRepository.findAllByStatusWithOrganization(EventStatus.PUBLISHED)
                .stream()
                .map(EventResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public EventResponse getEventById(Long eventId) {
        Event event = findEventOrThrow(eventId);
        return EventResponse.from(event);
    }

    @Transactional(readOnly = true)
    public List<EventResponse> getEventsByOrganization(Long organizationId) {
        return eventRepository.findAllByOrganizationIdWithOrganization(organizationId)
                .stream()
                .map(EventResponse::from)
                .toList();
    }

    @Transactional
    public EventResponse createEvent(Long organizationId, CreateEventRequest request) {
        Organization organization = organizationRepository.findById(organizationId)
                .orElseThrow(() -> new ResourceNotFoundException("Organization not found with id: " + organizationId));

        validateEventDate(request.getEventDate());

        Event event = new Event();
        event.setTitle(request.getTitle().trim());
        event.setDescription(trimToNull(request.getDescription()));
        event.setVenue(request.getVenue().trim());
        event.setEventDate(request.getEventDate());
        event.setTicketPrice(request.getTicketPrice());
        event.setTotalSeats(request.getTotalSeats());
        event.setAvailableSeats(request.getTotalSeats());
        event.setStatus(request.getStatus() != null ? request.getStatus() : EventStatus.DRAFT);
        event.setCategory(normalizeCategory(request.getCategory()));
        event.setOrganization(organization);

        Event saved = eventRepository.save(event);
        return EventResponse.from(saved);
    }

    @Transactional
    public EventResponse updateEvent(Long organizationId, Long eventId, UpdateEventRequest request) {
        Event event = findEventOrThrow(eventId);
        verifyOwnership(event, organizationId);

        if (request.getTitle() != null) {
            String trimmedTitle = request.getTitle().trim();
            if (trimmedTitle.isEmpty()) {
                throw new IllegalArgumentException("Event title must not be blank");
            }
            event.setTitle(trimmedTitle);
        }
        if (request.getDescription() != null) {
            event.setDescription(trimToNull(request.getDescription()));
        }
        if (request.getVenue() != null) {
            String trimmedVenue = request.getVenue().trim();
            if (trimmedVenue.isEmpty()) {
                throw new IllegalArgumentException("Venue must not be blank");
            }
            event.setVenue(trimmedVenue);
        }
        if (request.getEventDate() != null) {
            validateEventDate(request.getEventDate());
            event.setEventDate(request.getEventDate());
        }
        if (request.getTicketPrice() != null) {
            event.setTicketPrice(request.getTicketPrice());
        }
        if (request.getTotalSeats() != null) {
            int bookedSeats = event.getTotalSeats() - event.getAvailableSeats();
            if (request.getTotalSeats() < bookedSeats) {
                throw new IllegalArgumentException(
                        "Total seats cannot be less than already booked seats (" + bookedSeats + ")"
                );
            }
            event.setTotalSeats(request.getTotalSeats());
            event.setAvailableSeats(request.getTotalSeats() - bookedSeats);
        }
        if (request.getStatus() != null) {
            event.setStatus(request.getStatus());
        }
        if (request.getCategory() != null) {
            event.setCategory(normalizeCategory(request.getCategory()));
        }

        Event updated = eventRepository.save(event);
        return EventResponse.from(updated);
    }

    @Transactional
    public void deleteEvent(Long organizationId, Long eventId) {
        Event event = findEventOrThrow(eventId);
        verifyOwnership(event, organizationId);
        eventRepository.delete(event);
    }

    private Event findEventOrThrow(Long eventId) {
        return eventRepository.findByIdWithOrganization(eventId)
                .orElseThrow(() -> new ResourceNotFoundException("Event not found with id: " + eventId));
    }

    private void verifyOwnership(Event event, Long organizationId) {
        if (!event.getOrganization().getId().equals(organizationId)) {
            throw new AccessDeniedException("You do not have permission to modify this event");
        }
    }

    private void validateEventDate(LocalDateTime eventDate) {
        if (eventDate == null) {
            throw new IllegalArgumentException("Event date is required");
        }
        if (!eventDate.isAfter(LocalDateTime.now())) {
            throw new IllegalArgumentException("Event date must be in the future");
        }
        int year = eventDate.getYear();
        if (year < 2025 || year > 2099) {
            throw new IllegalArgumentException("Event year must be between 2025 and 2099");
        }
    }

    private String normalizeCategory(String category) {
        if (category == null || category.isBlank()) {
            return "EVENT";
        }
        String normalized = category.trim().toUpperCase(Locale.ROOT);
        if (!ALLOWED_CATEGORIES.contains(normalized)) {
            throw new IllegalArgumentException(
                    "Invalid category '" + category + "'. Allowed values: TECH, CONCERT, WORKSHOP, CULTURAL, BUSINESS"
            );
        }
        return normalized;
    }

    private static String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
