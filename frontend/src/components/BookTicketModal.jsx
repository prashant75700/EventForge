import { useEffect, useState } from 'react';
import apiClient, { getErrorMessage } from '../api/apiClient';
import { formatCurrency, formatEventDate } from '../utils/formatters';
import TicketStub from './TicketStub';

export default function BookTicketModal({ event, onClose, onBooked }) {
  const [attendeeName, setAttendeeName] = useState('');
  const [attendeeEmail, setAttendeeEmail] = useState('');
  const [attendeePhone, setAttendeePhone] = useState('');
  const [seatCount, setSeatCount] = useState(1);
  const [submitting, setSubmitting] = useState(false);
  const [error, setError] = useState('');
  const [confirmedBooking, setConfirmedBooking] = useState(null);

  useEffect(() => {
    if (!event) return undefined;
    document.body.style.overflow = 'hidden';
    return () => {
      document.body.style.overflow = '';
    };
  }, [event]);

  if (!event) return null;

  const maxSeats = Math.max(1, event.availableSeats ?? 1);
  const numericSeats = Math.min(maxSeats, Math.max(1, Number(seatCount) || 1));
  const totalPreview = numericSeats * Number(event.ticketPrice ?? 0);

  const handleSubmit = async (e) => {
    e.preventDefault();
    setError('');
    setSubmitting(true);

    try {
      const payload = {
        eventId: event.id,
        attendeeName: attendeeName.trim(),
        attendeeEmail: attendeeEmail.trim(),
        attendeePhone: attendeePhone.trim() || null,
        seatCount: numericSeats,
      };
      const { data } = await apiClient.post('/bookings', payload);
      setConfirmedBooking(data);
      if (onBooked) {
        onBooked(event.id, numericSeats);
      }
    } catch (err) {
      setError(getErrorMessage(err, 'Could not complete booking'));
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <div className="modal-backdrop" onClick={onClose}>
      <div
        className="modal-panel"
        onClick={(e) => e.stopPropagation()}
        role="dialog"
        aria-modal="true"
        aria-labelledby="book-modal-title"
      >
        <div className="modal-header">
          <div>
            <span className="heritage-pill pill-emerald" style={{ marginBottom: 8 }}>
              {formatEventDate(event.eventDate)}
            </span>
            <h2
              id="book-modal-title"
              className="serif"
              style={{ margin: 0, fontSize: '1.5rem', color: 'var(--ink-charcoal)' }}
            >
              {confirmedBooking ? 'Ticket Confirmed' : event.title}
            </h2>
            {!confirmedBooking && (
              <div style={{ color: 'var(--ink-secondary)', fontSize: '0.9rem', marginTop: 4 }}>
                {event.venue} · {event.availableSeats} seats remaining
              </div>
            )}
          </div>
          <button
            type="button"
            onClick={onClose}
            className="heritage-btn modal-close"
            aria-label="Close modal"
          >
            ✕
          </button>
        </div>

        {confirmedBooking ? (
          <div style={{ display: 'grid', gap: 16 }}>
            <TicketStub booking={confirmedBooking} subtitle="BOOKING CONFIRMED" />
            <button
              type="button"
              onClick={onClose}
              className="heritage-btn heritage-btn-emerald heritage-btn-full"
            >
              Back to Events
            </button>
          </div>
        ) : (
          <form onSubmit={handleSubmit} className="form-grid">
            {error && <div className="alert-box alert-error">{error}</div>}

            <div>
              <label className="heritage-label" htmlFor="attendeeName">
                Full Name
              </label>
              <input
                id="attendeeName"
                type="text"
                className="heritage-input"
                placeholder="Aarav Sharma"
                value={attendeeName}
                onChange={(e) => setAttendeeName(e.target.value)}
                required
                maxLength={150}
              />
            </div>

            <div>
              <label className="heritage-label" htmlFor="attendeeEmail">
                Email Address
              </label>
              <input
                id="attendeeEmail"
                type="email"
                className="heritage-input"
                placeholder="aarav@example.com"
                value={attendeeEmail}
                onChange={(e) => setAttendeeEmail(e.target.value)}
                required
                maxLength={150}
              />
            </div>

            <div className="form-row-2">
              <div>
                <label className="heritage-label" htmlFor="attendeePhone">
                  Phone (Optional)
                </label>
                <input
                  id="attendeePhone"
                  type="tel"
                  className="heritage-input"
                  placeholder="+91 98765 43210"
                  value={attendeePhone}
                  onChange={(e) => setAttendeePhone(e.target.value)}
                  maxLength={30}
                />
              </div>

              <div>
                <label className="heritage-label" htmlFor="seatCount">
                  Seat Count
                </label>
                <input
                  id="seatCount"
                  type="number"
                  className="heritage-input mono"
                  min={1}
                  max={maxSeats}
                  value={seatCount}
                  onChange={(e) => setSeatCount(e.target.value)}
                  required
                />
              </div>
            </div>

            <div className="booking-summary-box">
              <div>
                <div className="ticket-meta-label">Total Amount</div>
                <div style={{ fontSize: '0.84rem', color: 'var(--ink-secondary)', marginTop: 2 }}>
                  {numericSeats} × {formatCurrency(event.ticketPrice)}
                </div>
              </div>
              <div
                className="mono"
                style={{ fontSize: '1.35rem', fontWeight: 700, color: 'var(--emerald)' }}
              >
                {formatCurrency(totalPreview)}
              </div>
            </div>

            <button
              type="submit"
              disabled={submitting || event.availableSeats <= 0}
              className="heritage-btn heritage-btn-emerald heritage-btn-full"
              style={{ padding: '12px 18px', fontSize: '0.96rem' }}
            >
              {submitting ? 'Issuing Ticket...' : 'Confirm & Issue Ticket →'}
            </button>
          </form>
        )}
      </div>
    </div>
  );
}
