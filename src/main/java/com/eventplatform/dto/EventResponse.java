package com.eventplatform.dto;

import com.eventplatform.entity.Event;
import com.eventplatform.entity.EventStatus;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDateTime;

/**
 * Response payload representing event details and its owning organization summary.
 */
public class EventResponse {

    private Long id;
    private String title;
    private String description;
    private String venue;
    private LocalDateTime eventDate;
    private BigDecimal ticketPrice;
    private Integer totalSeats;
    private Integer availableSeats;
    private EventStatus status;
    private String category;
    private Instant createdAt;
    private Long organizationId;
    private String organizationName;

    public EventResponse() {
    }

    public EventResponse(
            Long id,
            String title,
            String description,
            String venue,
            LocalDateTime eventDate,
            BigDecimal ticketPrice,
            Integer totalSeats,
            Integer availableSeats,
            EventStatus status,
            String category,
            Instant createdAt,
            Long organizationId,
            String organizationName
    ) {
        this.id = id;
        this.title = title;
        this.description = description;
        this.venue = venue;
        this.eventDate = eventDate;
        this.ticketPrice = ticketPrice;
        this.totalSeats = totalSeats;
        this.availableSeats = availableSeats;
        this.status = status;
        this.category = category;
        this.createdAt = createdAt;
        this.organizationId = organizationId;
        this.organizationName = organizationName;
    }

    public static EventResponse from(Event event) {
        String rawCategory = event.getCategory();
        String resolvedCategory = (rawCategory == null || rawCategory.isBlank())
                ? "EVENT"
                : rawCategory.trim().toUpperCase();
        return new EventResponse(
                event.getId(),
                event.getTitle(),
                event.getDescription(),
                event.getVenue(),
                event.getEventDate(),
                event.getTicketPrice(),
                event.getTotalSeats(),
                event.getAvailableSeats(),
                event.getStatus(),
                resolvedCategory,
                event.getCreatedAt(),
                event.getOrganization().getId(),
                event.getOrganization().getName()
        );
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getVenue() {
        return venue;
    }

    public void setVenue(String venue) {
        this.venue = venue;
    }

    public LocalDateTime getEventDate() {
        return eventDate;
    }

    public void setEventDate(LocalDateTime eventDate) {
        this.eventDate = eventDate;
    }

    public BigDecimal getTicketPrice() {
        return ticketPrice;
    }

    public void setTicketPrice(BigDecimal ticketPrice) {
        this.ticketPrice = ticketPrice;
    }

    public Integer getTotalSeats() {
        return totalSeats;
    }

    public void setTotalSeats(Integer totalSeats) {
        this.totalSeats = totalSeats;
    }

    public Integer getAvailableSeats() {
        return availableSeats;
    }

    public void setAvailableSeats(Integer availableSeats) {
        this.availableSeats = availableSeats;
    }

    public EventStatus getStatus() {
        return status;
    }

    public void setStatus(EventStatus status) {
        this.status = status;
    }

    public String getCategory() {
        return category;
    }

    public void setCategory(String category) {
        this.category = category;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }

    public Long getOrganizationId() {
        return organizationId;
    }

    public void setOrganizationId(Long organizationId) {
        this.organizationId = organizationId;
    }

    public String getOrganizationName() {
        return organizationName;
    }

    public void setOrganizationName(String organizationName) {
        this.organizationName = organizationName;
    }
}
