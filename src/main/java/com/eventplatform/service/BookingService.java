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
import com.google.zxing.BarcodeFormat;
import com.google.zxing.EncodeHintType;
import com.google.zxing.WriterException;
import com.google.zxing.client.j2se.MatrixToImageWriter;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.qrcode.QRCodeWriter;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestClient;
import org.springframework.web.util.HtmlUtils;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.math.BigDecimal;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Base64;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Business logic for creating and querying ticket bookings.
 */
@Service
@Transactional
public class BookingService {

  private static final Logger log = LoggerFactory.getLogger(BookingService.class);

  private static final String BREVO_API_URL = "https://api.brevo.com/v3/smtp/email";
  private static final String CODE_PREFIX = "EVT-";
  private static final String HEX_CHARS = "0123456789ABCDEF";
  private static final int CODE_RANDOM_LENGTH = 6;
  private static final int QR_SIZE_PX = 220;
  private static final DateTimeFormatter TICKET_DATE_FORMAT = DateTimeFormatter
      .ofPattern("EEE, MMM d, yyyy 'at' h:mm a", Locale.ENGLISH);

  private final BookingRepository bookingRepository;
  private final EventRepository eventRepository;
  private final RestClient restClient;
  private final String brevoApiKey;
  private final String senderEmail;
  private final String senderName;
  private final SecureRandom secureRandom = new SecureRandom();

  public BookingService(
      BookingRepository bookingRepository,
      EventRepository eventRepository,
      @Value("${brevo.api.key:}") String brevoApiKey,
      @Value("${brevo.sender.email:}") String senderEmail,
      @Value("${brevo.sender.name:EventForge}") String senderName) {
    this.bookingRepository = bookingRepository;
    this.eventRepository = eventRepository;
    this.restClient = RestClient.create();
    this.brevoApiKey = brevoApiKey;
    this.senderEmail = senderEmail;
    this.senderName = senderName;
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
          "Not enough seats available. Requested: " + requestedSeats + ", Available: " + availableSeats);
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
    sendBoardingPassEmail(saved, event);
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

  private void sendBoardingPassEmail(Booking booking, Event event) {
    if (brevoApiKey == null || brevoApiKey.isBlank() || senderEmail == null || senderEmail.isBlank()) {
      log.warn("Brevo credentials missing; skipping boarding-pass email for booking {}", booking.getBookingCode());
      return;
    }
    try {
      byte[] qrPngBytes = generateQrCodePng(booking.getBookingCode());
      String qrBase64 = Base64.getEncoder().encodeToString(qrPngBytes);
      String attachmentName = "EventForge-Ticket-" + booking.getBookingCode() + ".png";

      Map<String, Object> payload = Map.of(
          "sender", Map.of("name", senderName, "email", senderEmail),
          "to", List.of(Map.of("email", booking.getAttendeeEmail(), "name", booking.getAttendeeName())),
          "subject", "EventForge Boarding Pass — " + event.getTitle() + " (" + booking.getBookingCode() + ")",
          "htmlContent", buildBoardingPassHtml(booking, event, qrBase64),
          "attachment", List.of(Map.of(
              "name", attachmentName,
              "content", qrBase64)));

      postToBrevo(payload);
    } catch (Exception ex) {
      log.warn("Failed to send boarding-pass email for booking {}: {}", booking.getBookingCode(), ex.getMessage());
    }
  }

  void postToBrevo(Map<String, Object> payload) {
    restClient.post()
        .uri(BREVO_API_URL)
        .header("api-key", brevoApiKey)
        .contentType(MediaType.APPLICATION_JSON)
        .body(payload)
        .retrieve()
        .toBodilessEntity();
  }

  private byte[] generateQrCodePng(String text) throws WriterException, IOException {
    QRCodeWriter writer = new QRCodeWriter();
    Map<EncodeHintType, Object> hints = Map.of(EncodeHintType.MARGIN, 1);
    BitMatrix bitMatrix = writer.encode(text, BarcodeFormat.QR_CODE, QR_SIZE_PX, QR_SIZE_PX, hints);
    try (ByteArrayOutputStream outputStream = new ByteArrayOutputStream()) {
      MatrixToImageWriter.writeToStream(bitMatrix, "PNG", outputStream);
      return outputStream.toByteArray();
    }
  }

  private String buildBoardingPassHtml(Booking booking, Event event, String qrBase64) {
    String title = HtmlUtils.htmlEscape(event.getTitle());
    String category = HtmlUtils.htmlEscape(
        event.getCategory() != null && !event.getCategory().isBlank() ? event.getCategory() : "EVENT");
    String venue = HtmlUtils.htmlEscape(
        event.getVenue() != null && !event.getVenue().isBlank() ? event.getVenue() : "Venue TBA");
    String formattedDate = event.getEventDate() != null
        ? HtmlUtils.htmlEscape(event.getEventDate().format(TICKET_DATE_FORMAT))
        : "Date TBA";
    String attendeeName = HtmlUtils.htmlEscape(booking.getAttendeeName());
    String bookingCode = HtmlUtils.htmlEscape(booking.getBookingCode());
    String seatLabel = booking.getSeatCount() == 1 ? "1 Seat" : booking.getSeatCount() + " Seats";
    String totalPaid = booking.getTotalAmount() != null
        ? "₹" + booking.getTotalAmount().setScale(2, java.math.RoundingMode.HALF_UP).toPlainString()
        : "₹0.00";

    return """
        <!DOCTYPE html>
        <html lang="en">
        <head>
          <meta charset="UTF-8" />
          <meta name="viewport" content="width=device-width, initial-scale=1.0" />
          <title>EventForge Boarding Pass</title>
        </head>
        <body style="margin:0;padding:24px;background-color:#FAF7F0;font-family:'Segoe UI',Roboto,Helvetica,Arial,sans-serif;color:#1C1917;">
          <table role="presentation" width="100%%" cellspacing="0" cellpadding="0" style="max-width:600px;margin:0 auto;background-color:#FFFFFF;border:1px solid #E5DEC9;border-radius:16px;overflow:hidden;box-shadow:0 8px 24px rgba(6,78,59,0.08);">
            <tr>
              <td style="background-color:#064E3B;padding:24px 28px;color:#FAF7F0;">
                <table role="presentation" width="100%%" cellspacing="0" cellpadding="0">
                  <tr>
                    <td>
                      <div style="font-size:11px;letter-spacing:2px;text-transform:uppercase;color:#A7F3D0;font-weight:700;">EventForge Official Pass</div>
                      <div style="font-size:22px;font-weight:700;margin-top:4px;color:#FAF7F0;">Boarding Pass</div>
                    </td>
                    <td align="right" style="vertical-align:top;">
                      <span style="display:inline-block;background-color:#FAF7F0;color:#064E3B;font-size:11px;font-weight:700;letter-spacing:1px;text-transform:uppercase;padding:5px 12px;border-radius:999px;">%s</span>
                    </td>
                  </tr>
                </table>
              </td>
            </tr>
            <tr>
              <td style="padding:28px;background-color:#FAF7F0;">
                <h1 style="margin:0 0 18px 0;font-size:24px;line-height:1.25;color:#064E3B;">%s</h1>
                <table role="presentation" width="100%%" cellspacing="0" cellpadding="0" style="border-collapse:collapse;">
                  <tr>
                    <td style="padding:8px 0;width:50%%;vertical-align:top;">
                      <div style="font-size:11px;text-transform:uppercase;letter-spacing:1px;color:#78716C;font-weight:600;">Attendee</div>
                      <div style="font-size:15px;font-weight:600;color:#1C1917;margin-top:3px;">%s</div>
                    </td>
                    <td style="padding:8px 0;width:50%%;vertical-align:top;">
                      <div style="font-size:11px;text-transform:uppercase;letter-spacing:1px;color:#78716C;font-weight:600;">Date &amp; Time</div>
                      <div style="font-size:15px;font-weight:600;color:#1C1917;margin-top:3px;">%s</div>
                    </td>
                  </tr>
                  <tr>
                    <td style="padding:12px 0 8px 0;vertical-align:top;">
                      <div style="font-size:11px;text-transform:uppercase;letter-spacing:1px;color:#78716C;font-weight:600;">Venue</div>
                      <div style="font-size:15px;font-weight:600;color:#1C1917;margin-top:3px;">%s</div>
                    </td>
                    <td style="padding:12px 0 8px 0;vertical-align:top;">
                      <div style="font-size:11px;text-transform:uppercase;letter-spacing:1px;color:#78716C;font-weight:600;">Seats &amp; Total Paid</div>
                      <div style="font-size:15px;font-weight:600;color:#064E3B;margin-top:3px;">%s &middot; %s</div>
                    </td>
                  </tr>
                </table>
              </td>
            </tr>
            <tr>
              <td style="padding:0 24px;background-color:#FAF7F0;">
                <div style="border-top:2px dashed #064E3B;opacity:0.35;height:1px;"></div>
              </td>
            </tr>
            <tr>
              <td style="padding:24px 28px 28px 28px;background-color:#FAF7F0;">
                <table role="presentation" width="100%%" cellspacing="0" cellpadding="0">
                  <tr>
                    <td style="vertical-align:middle;">
                      <div style="font-size:11px;text-transform:uppercase;letter-spacing:1.2px;color:#78716C;font-weight:600;">Ticket Serial Code</div>
                      <div style="font-size:26px;font-weight:800;letter-spacing:2px;color:#064E3B;font-family:'Courier New',Courier,monospace;margin:6px 0 8px 0;">%s</div>
                      <div style="font-size:12px;color:#57534E;line-height:1.5;">Present this QR code or serial number at the venue entrance. A PNG copy is also attached for offline access.</div>
                    </td>
                    <td align="right" style="vertical-align:middle;padding-left:16px;">
                      <div style="background-color:#FFFFFF;padding:8px;border:1px solid #E5DEC9;border-radius:10px;display:inline-block;">
                        <img src="data:image/png;base64,%s" alt="Ticket QR Code" width="120" height="120" style="display:block;border:0;" />
                      </div>
                    </td>
                  </tr>
                </table>
              </td>
            </tr>
          </table>
        </body>
        </html>
        """
        .formatted(category, title, attendeeName, formattedDate, venue, seatLabel, totalPaid, bookingCode, qrBase64);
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