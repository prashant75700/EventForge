import { useState } from 'react';
import { formatCurrency, formatEventDate } from '../utils/formatters';

export default function TicketStub({ booking, subtitle = 'VERIFIED ENTRY PASS' }) {
  const [copied, setCopied] = useState(false);

  if (!booking) return null;

  const handleCopy = async () => {
    try {
      await navigator.clipboard.writeText(booking.bookingCode);
      setCopied(true);
      setTimeout(() => setCopied(false), 2000);
    } catch {
      setCopied(false);
    }
  };

  return (
    <div className="ticket-stub">
      <div className="ticket-stub-header">
        <div>
          <div className="ticket-stub-kicker">{subtitle}</div>
          <div className="ticket-stub-title">{booking.eventTitle}</div>
        </div>
        <span className="heritage-pill pill-amber">{booking.status || 'CONFIRMED'}</span>
      </div>

      <div className="ticket-stub-body">
        <div className="ticket-meta-grid">
          <div>
            <div className="ticket-meta-label">Attendee</div>
            <div className="ticket-meta-value">{booking.attendeeName}</div>
            <div style={{ fontSize: '0.82rem', color: 'var(--ink-secondary)' }}>
              {booking.attendeeEmail}
            </div>
            {booking.attendeePhone && (
              <div style={{ fontSize: '0.82rem', color: 'var(--ink-secondary)' }}>
                {booking.attendeePhone}
              </div>
            )}
          </div>

          <div>
            <div className="ticket-meta-label">Date &amp; Time</div>
            <div className="ticket-meta-value">{formatEventDate(booking.eventDate)}</div>
          </div>

          <div>
            <div className="ticket-meta-label">Venue</div>
            <div className="ticket-meta-value">{booking.venue}</div>
          </div>

          <div>
            <div className="ticket-meta-label">Seats &amp; Total</div>
            <div className="ticket-meta-value">
              {booking.seatCount} {booking.seatCount === 1 ? 'Seat' : 'Seats'} ·{' '}
              <span className="mono">{formatCurrency(booking.totalAmount)}</span>
            </div>
          </div>
        </div>
      </div>

      <div className="ticket-perforation" aria-hidden="true" />

      <div className="ticket-stub-footer">
        <div>
          <div className="ticket-meta-label" style={{ marginBottom: 4 }}>
            Ticket Serial
          </div>
          <div className="ticket-serial">{booking.bookingCode}</div>
        </div>

        <button
          type="button"
          onClick={handleCopy}
          className="heritage-btn heritage-btn-gold"
        >
          {copied ? 'Copied!' : 'Copy Code'}
        </button>
      </div>
    </div>
  );
}
