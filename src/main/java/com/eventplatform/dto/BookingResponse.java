package com.eventplatform.dto;

import com.eventplatform.entity.Booking;
import com.eventplatform.entity.BookingStatus;
import com.eventplatform.entity.Event;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Response payload representing a ticket booking and summary details of its event.
 */
public class BookingResponse {

    private Long id;
    private String bookingCode;
    private String attendeeName;
    private String attendeeEmail;
    private String attendeePhone;
    private Integer seatCount;
    private BigDecimal totalAmount;
    private BookingStatus status;
    private LocalDateTime bookedAt;
    private Long eventId;
    private String eventTitle;
    private LocalDateTime eventDate;
    private String venue;

    public BookingResponse() {
    }

    public BookingResponse(
            Long id,
            String bookingCode,
            String attendeeName,
            String attendeeEmail,
            String attendeePhone,
            Integer seatCount,
            BigDecimal totalAmount,
            BookingStatus status,
            LocalDateTime bookedAt,
            Long eventId,
            String eventTitle,
            LocalDateTime eventDate,
            String venue
    ) {
        this.id = id;
        this.bookingCode = bookingCode;
        this.attendeeName = attendeeName;
        this.attendeeEmail = attendeeEmail;
        this.attendeePhone = attendeePhone;
        this.seatCount = seatCount;
        this.totalAmount = totalAmount;
        this.status = status;
        this.bookedAt = bookedAt;
        this.eventId = eventId;
        this.eventTitle = eventTitle;
        this.eventDate = eventDate;
        this.venue = venue;
    }

    public static BookingResponse from(Booking booking) {
        Event event = booking.getEvent();
        return new BookingResponse(
                booking.getId(),
                booking.getBookingCode(),
                booking.getAttendeeName(),
                booking.getAttendeeEmail(),
                booking.getAttendeePhone(),
                booking.getSeatCount(),
                booking.getTotalAmount(),
                booking.getStatus(),
                booking.getBookedAt(),
                event.getId(),
                event.getTitle(),
                event.getEventDate(),
                event.getVenue()
        );
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getBookingCode() {
        return bookingCode;
    }

    public void setBookingCode(String bookingCode) {
        this.bookingCode = bookingCode;
    }

    public String getAttendeeName() {
        return attendeeName;
    }

    public void setAttendeeName(String attendeeName) {
        this.attendeeName = attendeeName;
    }

    public String getAttendeeEmail() {
        return attendeeEmail;
    }

    public void setAttendeeEmail(String attendeeEmail) {
        this.attendeeEmail = attendeeEmail;
    }

    public String getAttendeePhone() {
        return attendeePhone;
    }

    public void setAttendeePhone(String attendeePhone) {
        this.attendeePhone = attendeePhone;
    }

    public Integer getSeatCount() {
        return seatCount;
    }

    public void setSeatCount(Integer seatCount) {
        this.seatCount = seatCount;
    }

    public BigDecimal getTotalAmount() {
        return totalAmount;
    }

    public void setTotalAmount(BigDecimal totalAmount) {
        this.totalAmount = totalAmount;
    }

    public BookingStatus getStatus() {
        return status;
    }

    public void setStatus(BookingStatus status) {
        this.status = status;
    }

    public LocalDateTime getBookedAt() {
        return bookedAt;
    }

    public void setBookedAt(LocalDateTime bookedAt) {
        this.bookedAt = bookedAt;
    }

    public Long getEventId() {
        return eventId;
    }

    public void setEventId(Long eventId) {
        this.eventId = eventId;
    }

    public String getEventTitle() {
        return eventTitle;
    }

    public void setEventTitle(String eventTitle) {
        this.eventTitle = eventTitle;
    }

    public LocalDateTime getEventDate() {
        return eventDate;
    }

    public void setEventDate(LocalDateTime eventDate) {
        this.eventDate = eventDate;
    }

    public String getVenue() {
        return venue;
    }

    public void setVenue(String venue) {
        this.venue = venue;
    }
}
