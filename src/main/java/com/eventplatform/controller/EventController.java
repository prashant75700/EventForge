package com.eventplatform.controller;

import com.eventplatform.dto.BookingResponse;
import com.eventplatform.dto.CreateEventRequest;
import com.eventplatform.dto.EventResponse;
import com.eventplatform.dto.UpdateEventRequest;
import com.eventplatform.entity.Organization;
import com.eventplatform.exception.ResourceNotFoundException;
import com.eventplatform.repository.OrganizationRepository;
import com.eventplatform.security.OrganizationUserDetails;
import com.eventplatform.service.BookingService;
import com.eventplatform.service.EventService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * REST controller for public event discovery and authenticated organization event management.
 */
@RestController
@RequestMapping("/api/events")
public class EventController {

    private final EventService eventService;
    private final BookingService bookingService;
    private final OrganizationRepository organizationRepository;

    public EventController(
            EventService eventService,
            BookingService bookingService,
            OrganizationRepository organizationRepository
    ) {
        this.eventService = eventService;
        this.bookingService = bookingService;
        this.organizationRepository = organizationRepository;
    }

    @GetMapping
    public ResponseEntity<List<EventResponse>> getPublishedEvents() {
        return ResponseEntity.ok(eventService.getPublishedEvents());
    }

    @GetMapping("/{id}")
    public ResponseEntity<EventResponse> getEventById(@PathVariable Long id) {
        return ResponseEntity.ok(eventService.getEventById(id));
    }

    @PostMapping
    public ResponseEntity<EventResponse> createEvent(
            @Valid @RequestBody CreateEventRequest request,
            Authentication authentication
    ) {
        Long organizationId = resolveOrganizationId(authentication);
        EventResponse created = eventService.createEvent(organizationId, request);
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @GetMapping("/my")
    public ResponseEntity<List<EventResponse>> getMyEvents(Authentication authentication) {
        Long organizationId = resolveOrganizationId(authentication);
        return ResponseEntity.ok(eventService.getEventsByOrganization(organizationId));
    }

    @PutMapping("/{id}")
    public ResponseEntity<EventResponse> updateEvent(
            @PathVariable Long id,
            @Valid @RequestBody UpdateEventRequest request,
            Authentication authentication
    ) {
        Long organizationId = resolveOrganizationId(authentication);
        return ResponseEntity.ok(eventService.updateEvent(organizationId, id, request));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteEvent(@PathVariable Long id, Authentication authentication) {
        Long organizationId = resolveOrganizationId(authentication);
        eventService.deleteEvent(organizationId, id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/{eventId}/bookings")
    public ResponseEntity<List<BookingResponse>> getEventBookings(
            @PathVariable Long eventId,
            Authentication authentication
    ) {
        Long organizationId = resolveOrganizationId(authentication);
        return ResponseEntity.ok(bookingService.getBookingsForEvent(organizationId, eventId));
    }

    private Long resolveOrganizationId(Authentication authentication) {
        if (authentication == null || !authentication.isAuthenticated()) {
            throw new AccessDeniedException("Authentication is required");
        }
        if (authentication.getPrincipal() instanceof OrganizationUserDetails userDetails) {
            return userDetails.getId();
        }
        return organizationRepository.findByEmailIgnoreCase(authentication.getName())
                .map(Organization::getId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Organization not found with email: " + authentication.getName()
                ));
    }
}
