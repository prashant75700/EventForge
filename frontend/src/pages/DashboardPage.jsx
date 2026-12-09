import { useEffect, useMemo, useState } from 'react';
import apiClient, { getErrorMessage, getOrganization } from '../api/apiClient';
import { formatCurrency, formatEventDate } from '../utils/formatters';

function toLocalDateTimePayload(value) {
  if (!value) return '';
  return value.length === 16 ? `${value}:00` : value;
}

function getCurrentLocalDateTimeMin() {
  const now = new Date();
  const pad = (n) => String(n).padStart(2, '0');
  const year = now.getFullYear();
  const month = pad(now.getMonth() + 1);
  const day = pad(now.getDate());
  const hours = pad(now.getHours());
  const minutes = pad(now.getMinutes());
  return `${year}-${month}-${day}T${hours}:${minutes}`;
}

const CATEGORY_OPTIONS = [
  { label: 'Tech', value: 'TECH' },
  { label: 'Concert', value: 'CONCERT' },
  { label: 'Workshop', value: 'WORKSHOP' },
  { label: 'Cultural', value: 'CULTURAL' },
  { label: 'Business', value: 'BUSINESS' },
];

const CATEGORY_PILL_MAP = {
  TECH: 'pill-tech',
  CONCERT: 'pill-concert',
  WORKSHOP: 'pill-workshop',
  CULTURAL: 'pill-cultural',
  BUSINESS: 'pill-business',
  EVENT: 'pill-event',
};

export default function DashboardPage() {
  const organization = getOrganization();

  const [events, setEvents] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  // Create event form state
  const [title, setTitle] = useState('');
  const [description, setDescription] = useState('');
  const [venue, setVenue] = useState('');
  const [eventDate, setEventDate] = useState('');
  const [ticketPrice, setTicketPrice] = useState('499');
  const [totalSeats, setTotalSeats] = useState('100');
  const [status, setStatus] = useState('PUBLISHED');
  const [category, setCategory] = useState('TECH');
  const [creating, setCreating] = useState(false);
  const [formMsg, setFormMsg] = useState('');
  const [formErr, setFormErr] = useState('');

  // Attendees modal state
  const [attendeesEvent, setAttendeesEvent] = useState(null);
  const [attendees, setAttendees] = useState([]);
  const [loadingAttendees, setLoadingAttendees] = useState(false);
  const [attendeesError, setAttendeesError] = useState('');

  useEffect(() => {
    if (!attendeesEvent) return undefined;
    document.body.style.overflow = 'hidden';
    return () => {
      document.body.style.overflow = '';
    };
  }, [attendeesEvent]);

  const loadMyEvents = async () => {
    setLoading(true);
    setError('');
    try {
      const { data } = await apiClient.get('/events/my');
      setEvents(Array.isArray(data) ? data : []);
    } catch (err) {
      setError(getErrorMessage(err, 'Failed to load your events'));
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    let active = true;
    apiClient
      .get('/events/my')
      .then(({ data }) => {
        if (active) setEvents(Array.isArray(data) ? data : []);
      })
      .catch((err) => {
        if (active) setError(getErrorMessage(err, 'Failed to load your events'));
      })
      .finally(() => {
        if (active) setLoading(false);
      });
    return () => {
      active = false;
    };
  }, []);

  const stats = useMemo(() => {
    const totalEvents = events.length;
    const totalSeatsSold = events.reduce((acc, ev) => {
      const total = Number(ev.totalSeats ?? 0);
      const avail = Number(ev.availableSeats ?? 0);
      return acc + Math.max(0, total - avail);
    }, 0);
    const publishedCount = events.filter((ev) => ev.status === 'PUBLISHED').length;
    return { totalEvents, totalSeatsSold, publishedCount };
  }, [events]);

  const handleCreateEvent = async (e) => {
    e.preventDefault();
    setFormErr('');
    setFormMsg('');

    const yearStr = eventDate.split('-')[0];
    const yearNum = Number(yearStr);
    const parsedDate = new Date(eventDate);
    if (!eventDate || Number.isNaN(parsedDate.getTime()) || yearStr.length !== 4 || yearNum < 2025 || yearNum > 2099) {
      setFormErr('Please enter a valid event date with a 4-digit year between 2025 and 2099.');
      return;
    }
    if (parsedDate <= new Date()) {
      setFormErr('Event date and time must be in the future.');
      return;
    }

    setCreating(true);
    try {
      const payload = {
        title: title.trim(),
        description: description.trim() || null,
        venue: venue.trim(),
        eventDate: toLocalDateTimePayload(eventDate),
        ticketPrice: Number(ticketPrice),
        totalSeats: Number(totalSeats),
        status,
        category,
      };
      const { data } = await apiClient.post('/events', payload);
      setEvents((prev) => [data, ...prev]);
      setTitle('');
      setDescription('');
      setVenue('');
      setEventDate('');
      setTicketPrice('499');
      setTotalSeats('100');
      setStatus('PUBLISHED');
      setCategory('TECH');
      setFormMsg(`Event "${data.title}" created!`);
    } catch (err) {
      setFormErr(getErrorMessage(err, 'Could not create event'));
    } finally {
      setCreating(false);
    }
  };

  const handleDeleteEvent = async (eventId, eventTitle) => {
    if (!window.confirm(`Delete "${eventTitle}"? This cannot be undone.`)) return;
    try {
      await apiClient.delete(`/events/${eventId}`);
      setEvents((prev) => prev.filter((ev) => ev.id !== eventId));
    } catch (err) {
      setError(getErrorMessage(err, 'Failed to delete event'));
    }
  };

  const handleOpenAttendees = async (ev) => {
    setAttendeesEvent(ev);
    setAttendees([]);
    setAttendeesError('');
    setLoadingAttendees(true);
    try {
      const { data } = await apiClient.get(`/events/${ev.id}/bookings`);
      setAttendees(Array.isArray(data) ? data : []);
    } catch (err) {
      setAttendeesError(getErrorMessage(err, 'Failed to load attendees'));
    } finally {
      setLoadingAttendees(false);
    }
  };

  return (
    <main className="container" style={{ paddingTop: 32 }}>
      <div style={{ marginBottom: 24 }}>
        <span className="heritage-pill pill-emerald" style={{ marginBottom: 10 }}>
          Organizer Hub
        </span>
        <h1
          className="serif"
          style={{
            margin: '0 0 6px',
            fontSize: '2.2rem',
            color: 'var(--emerald)',
            letterSpacing: '-0.01em',
          }}
        >
          {organization?.name ? `${organization.name} Dashboard` : 'Organizer Dashboard'}
        </h1>
        <p style={{ margin: 0, color: 'var(--ink-secondary)' }}>
          Publish new events, monitor ticket sales, and inspect attendee bookings.
        </p>
      </div>

      {/* Quick Stats */}
      <section className="stats-grid" aria-label="Organizer statistics">
        <div className="heritage-card stat-card">
          <div className="ticket-meta-label">Total Events</div>
          <div className="stat-value">{stats.totalEvents}</div>
        </div>

        <div className="heritage-card stat-card">
          <div className="ticket-meta-label">Total Seats Sold</div>
          <div className="stat-value" style={{ color: 'var(--gold)' }}>
            {stats.totalSeatsSold}
          </div>
        </div>

        <div className="heritage-card stat-card">
          <div className="ticket-meta-label">Published Live</div>
          <div className="stat-value">{stats.publishedCount}</div>
        </div>
      </section>

      {error && (
        <div className="alert-box alert-error" style={{ marginBottom: 20 }}>
          {error}
        </div>
      )}

      <div className="dashboard-split">
        {/* Create / Publish Event Form */}
        <section className="heritage-card" style={{ padding: 24 }}>
          <h2
            className="serif"
            style={{ margin: '0 0 16px', fontSize: '1.35rem', color: 'var(--ink-charcoal)' }}
          >
            Create / Publish Event
          </h2>
          <form onSubmit={handleCreateEvent} className="form-grid">
            {formErr && <div className="alert-box alert-error">{formErr}</div>}
            {formMsg && <div className="alert-box alert-success">{formMsg}</div>}

            <div>
              <label className="heritage-label" htmlFor="evTitle">
                Event Title
              </label>
              <input
                id="evTitle"
                type="text"
                className="heritage-input"
                placeholder="Acoustic Evening at the Courtyard"
                value={title}
                onChange={(e) => setTitle(e.target.value)}
                required
                maxLength={200}
              />
            </div>

            <div>
              <label className="heritage-label" htmlFor="evVenue">
                Venue
              </label>
              <input
                id="evVenue"
                type="text"
                className="heritage-input"
                placeholder="Indiranagar Loft, Bengaluru"
                value={venue}
                onChange={(e) => setVenue(e.target.value)}
                required
                maxLength={255}
              />
            </div>

            <div>
              <label className="heritage-label" htmlFor="evDate">
                Event Date &amp; Time
              </label>
              <input
                id="evDate"
                type="datetime-local"
                className="heritage-input"
                min={getCurrentLocalDateTimeMin()}
                max="2099-12-31T23:59"
                value={eventDate}
                onChange={(e) => setEventDate(e.target.value)}
                required
              />
            </div>

            <div className="form-row-2">
              <div>
                <label className="heritage-label" htmlFor="evPrice">
                  Ticket Price (₹)
                </label>
                <input
                  id="evPrice"
                  type="number"
                  min={0}
                  step="0.01"
                  className="heritage-input mono"
                  value={ticketPrice}
                  onChange={(e) => setTicketPrice(e.target.value)}
                  required
                />
              </div>

              <div>
                <label className="heritage-label" htmlFor="evSeats">
                  Total Seats
                </label>
                <input
                  id="evSeats"
                  type="number"
                  min={1}
                  className="heritage-input mono"
                  value={totalSeats}
                  onChange={(e) => setTotalSeats(e.target.value)}
                  required
                />
              </div>
            </div>

            <div className="form-row-2">
              <div>
                <label className="heritage-label" htmlFor="evCategory">
                  Category
                </label>
                <select
                  id="evCategory"
                  className="heritage-input"
                  value={category}
                  onChange={(e) => setCategory(e.target.value)}
                >
                  {CATEGORY_OPTIONS.map((opt) => (
                    <option key={opt.value} value={opt.value}>
                      {opt.label}
                    </option>
                  ))}
                </select>
              </div>

              <div>
                <label className="heritage-label" htmlFor="evStatus">
                  Status
                </label>
                <select
                  id="evStatus"
                  className="heritage-input"
                  value={status}
                  onChange={(e) => setStatus(e.target.value)}
                >
                  <option value="PUBLISHED">PUBLISHED (Live on Discover)</option>
                  <option value="DRAFT">DRAFT (Hidden)</option>
                </select>
              </div>
            </div>

            <div>
              <label className="heritage-label" htmlFor="evDesc">
                Description (Optional)
              </label>
              <textarea
                id="evDesc"
                rows={3}
                className="heritage-input"
                placeholder="Doors open at 6:30 PM. Present your EVT serial at the gate."
                value={description}
                onChange={(e) => setDescription(e.target.value)}
              />
            </div>

            <button
              type="submit"
              disabled={creating}
              className="heritage-btn heritage-btn-emerald heritage-btn-full"
              style={{ marginTop: 4 }}
            >
              {creating ? 'Publishing...' : 'Create Event →'}
            </button>
          </form>
        </section>

        {/* Organization's Events List */}
        <section style={{ display: 'grid', gap: 16 }}>
          <div style={{ display: 'flex', alignItems: 'center', justifyContent: 'space-between' }}>
            <h2 className="serif" style={{ margin: 0, fontSize: '1.4rem', color: 'var(--ink-charcoal)' }}>
              Your Events ({events.length})
            </h2>
            <button type="button" onClick={loadMyEvents} className="heritage-btn">
              Refresh
            </button>
          </div>

          {loading ? (
            <div className="heritage-card" style={{ padding: 32, textAlign: 'center', color: 'var(--ink-secondary)' }}>
              Loading your events...
            </div>
          ) : events.length === 0 ? (
            <div className="heritage-card" style={{ padding: 36, textAlign: 'center' }}>
              <h3 className="serif" style={{ margin: '0 0 6px' }}>
                No events yet
              </h3>
              <p style={{ margin: 0, color: 'var(--ink-secondary)' }}>
                Use the form on the left to publish your first event.
              </p>
            </div>
          ) : (
            events.map((ev) => {
              const seatsSold = Math.max(0, (ev.totalSeats ?? 0) - (ev.availableSeats ?? 0));
              return (
                <article key={ev.id} className="heritage-card" style={{ padding: 22 }}>
                  <div
                    style={{
                      display: 'flex',
                      justifyContent: 'space-between',
                      alignItems: 'flex-start',
                      gap: 12,
                      flexWrap: 'wrap',
                      marginBottom: 12,
                    }}
                  >
                    <div>
                      <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap', marginBottom: 10 }}>
                        <span
                          className={`heritage-pill ${
                            ev.status === 'PUBLISHED' ? 'pill-emerald' : 'pill-neutral'
                          }`}
                        >
                          {ev.status}
                        </span>
                        <span
                          className={`heritage-pill ${
                            CATEGORY_PILL_MAP[(ev.category || 'EVENT').toUpperCase()] || 'pill-event'
                          }`}
                        >
                          {(ev.category || 'EVENT').toUpperCase()}
                        </span>
                        <span className="heritage-pill pill-amber">
                          {formatEventDate(ev.eventDate)}
                        </span>
                      </div>
                      <h3 className="serif" style={{ margin: '0 0 6px', fontSize: '1.28rem' }}>
                        {ev.title}
                      </h3>
                      <div className="event-meta-row" style={{ marginBottom: 0 }}>
                        <svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2" strokeLinecap="round" strokeLinejoin="round" aria-hidden="true">
                          <path d="M21 10c0 7-9 13-9 13s-9-6-9-13a9 9 0 0 1 18 0z" />
                          <circle cx="12" cy="10" r="3" />
                        </svg>
                        <span>{ev.venue}</span>
                      </div>
                    </div>

                    <span className="price-tag">{formatCurrency(ev.ticketPrice)}</span>
                  </div>

                  <div
                    style={{
                      display: 'flex',
                      alignItems: 'center',
                      justifyContent: 'space-between',
                      gap: 12,
                      flexWrap: 'wrap',
                      paddingTop: 14,
                      borderTop: '1px solid var(--border-heritage)',
                    }}
                  >
                    <div
                      className="mono"
                      style={{ fontSize: '0.86rem', fontWeight: 600, color: 'var(--ink-secondary)' }}
                    >
                      Sold: {seatsSold} / {ev.totalSeats} ({ev.availableSeats} left)
                    </div>

                    <div style={{ display: 'flex', gap: 10, flexWrap: 'wrap' }}>
                      <button
                        type="button"
                        onClick={() => handleOpenAttendees(ev)}
                        className="heritage-btn heritage-btn-gold"
                      >
                        Attendees
                      </button>
                      <button
                        type="button"
                        onClick={() => handleDeleteEvent(ev.id, ev.title)}
                        className="heritage-btn heritage-btn-danger"
                      >
                        Delete
                      </button>
                    </div>
                  </div>
                </article>
              );
            })
          )}
        </section>
      </div>

      {/* Attendees Modal */}
      {attendeesEvent && (
        <div className="modal-backdrop" onClick={() => setAttendeesEvent(null)}>
          <div
            className="modal-panel modal-panel-wide"
            onClick={(e) => e.stopPropagation()}
            role="dialog"
            aria-modal="true"
            aria-labelledby="attendees-modal-title"
          >
            <div className="modal-header">
              <div>
                <span className="heritage-pill pill-amber" style={{ marginBottom: 8 }}>
                  Attendee Roster
                </span>
                <h2
                  id="attendees-modal-title"
                  className="serif"
                  style={{ margin: 0, fontSize: '1.45rem', color: 'var(--ink-charcoal)' }}
                >
                  {attendeesEvent.title}
                </h2>
              </div>
              <button
                type="button"
                onClick={() => setAttendeesEvent(null)}
                className="heritage-btn modal-close"
                aria-label="Close attendees modal"
              >
                ✕
              </button>
            </div>

            {attendeesError && (
              <div className="alert-box alert-error" style={{ marginBottom: 14 }}>
                {attendeesError}
              </div>
            )}

            {loadingAttendees ? (
              <div className="heritage-card" style={{ padding: 24, textAlign: 'center', color: 'var(--ink-secondary)' }}>
                Loading bookings...
              </div>
            ) : attendees.length === 0 ? (
              <div className="heritage-card" style={{ padding: 24, textAlign: 'center', color: 'var(--ink-secondary)' }}>
                No bookings recorded for this event yet.
              </div>
            ) : (
              <div className="heritage-table-wrap">
                <table className="heritage-table">
                  <thead>
                    <tr>
                      <th>Code</th>
                      <th>Attendee</th>
                      <th>Contact</th>
                      <th>Seats</th>
                      <th>Total</th>
                      <th>Status</th>
                    </tr>
                  </thead>
                  <tbody>
                    {attendees.map((b) => (
                      <tr key={b.id}>
                        <td className="mono" style={{ fontWeight: 700, color: 'var(--emerald)' }}>
                          {b.bookingCode}
                        </td>
                        <td style={{ fontWeight: 600 }}>{b.attendeeName}</td>
                        <td>
                          <div>{b.attendeeEmail}</div>
                          {b.attendeePhone && (
                            <div style={{ fontSize: '0.78rem', color: 'var(--ink-secondary)' }}>
                              {b.attendeePhone}
                            </div>
                          )}
                        </td>
                        <td className="mono" style={{ fontWeight: 600 }}>
                          {b.seatCount}
                        </td>
                        <td className="mono" style={{ fontWeight: 600 }}>
                          {formatCurrency(b.totalAmount)}
                        </td>
                        <td>
                          <span className="heritage-pill pill-emerald">{b.status}</span>
                        </td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
            )}
          </div>
        </div>
      )}
    </main>
  );
}
