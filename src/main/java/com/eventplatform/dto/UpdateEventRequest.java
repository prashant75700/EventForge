package com.eventplatform.dto;

import com.eventplatform.entity.EventStatus;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Request payload for updating an existing event.
 */
public class UpdateEventRequest {

    @Size(min = 1, max = 200, message = "Event title must be between 1 and 200 characters")
    private String title;

    private String description;

    @Size(min = 1, max = 255, message = "Venue must be between 1 and 255 characters")
    private String venue;

    private LocalDateTime eventDate;

    @DecimalMin(value = "0.00", inclusive = true, message = "Ticket price must be zero or positive")
    private BigDecimal ticketPrice;

    @Min(value = 1, message = "Total seats must be at least 1")
    private Integer totalSeats;

    private EventStatus status;

    @Size(max = 40, message = "Category must not exceed 40 characters")
    private String category;

    public UpdateEventRequest() {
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
}
