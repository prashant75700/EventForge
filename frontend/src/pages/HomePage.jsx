import { useEffect, useMemo, useState } from 'react';
import { useNavigate } from 'react-router-dom';
import apiClient, { getErrorMessage } from '../api/apiClient';
import { formatCurrency, formatEventDate, isSellingFast } from '../utils/formatters';
import BookTicketModal from '../components/BookTicketModal';

const CATEGORY_TABS = ['All', 'Tech', 'Concert', 'Workshop', 'Cultural', 'Business'];

const CATEGORY_PILL_MAP = {
  TECH: 'pill-tech',
  CONCERT: 'pill-concert',
  WORKSHOP: 'pill-workshop',
  CULTURAL: 'pill-cultural',
  BUSINESS: 'pill-business',
  EVENT: 'pill-event',
};

function getCategoryMeta(rawCategory) {
  const normalized = (rawCategory || 'EVENT').trim().toUpperCase();
  return {
    label: normalized,
    pillClass: CATEGORY_PILL_MAP[normalized] || 'pill-event',
  };
}

export default function HomePage() {
  const navigate = useNavigate();
  const [events, setEvents] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [searchQuery, setSearchQuery] = useState('');
  const [activeCategory, setActiveCategory] = useState('All');
  const [ticketCode, setTicketCode] = useState('');
  const [selectedEvent, setSelectedEvent] = useState(null);

  useEffect(() => {
    let active = true;
    const loadEvents = async () => {
      setLoading(true);
      setError('');
      try {
        const { data } = await apiClient.get('/events');
        if (active) {
          setEvents(Array.isArray(data) ? data : []);
        }
      } catch (err) {
        if (active) {
          setError(getErrorMessage(err, 'Failed to load published events'));
        }
      } finally {
        if (active) setLoading(false);
      }
    };
    loadEvents();
    return () => {
      active = false;
    };
  }, []);

  const filteredEvents = useMemo(() => {
    const q = searchQuery.trim().toLowerCase();
    return events
      .filter((ev) => !ev.status || ev.status === 'PUBLISHED')
      .filter((ev) => {
        if (activeCategory !== 'All') {
          const eventCategory = (ev.category || 'EVENT').trim().toUpperCase();
          if (eventCategory !== activeCategory.toUpperCase()) return false;
        }
        if (!q) return true;
        const titleMatch = ev.title?.toLowerCase().includes(q);
        const venueMatch = ev.venue?.toLowerCase().includes(q);
        const descMatch = ev.description?.toLowerCase().includes(q);
        const orgMatch = ev.organizationName?.toLowerCase().includes(q);
        return Boolean(titleMatch || venueMatch || descMatch || orgMatch);
      });
  }, [events, searchQuery, activeCategory]);

  const handleBooked = (eventId, seatsBooked) => {
    setEvents((prev) =>
      prev.map((ev) =>
        ev.id === eventId
          ? { ...ev, availableSeats: Math.max(0, (ev.availableSeats ?? 0) - seatsBooked) }
          : ev
      )
    );
  };

  const handleLookupSubmit = (e) => {
    e.preventDefault();
    const cleaned = ticketCode.trim().toUpperCase();
    if (!cleaned) {
      navigate('/lookup');
      return;
    }
    navigate(`/lookup?code=${encodeURIComponent(cleaned)}`);
  };

  return (
    <main className="container">
      <section className="hero-section">
        <h1 className="hero-title">Upcoming Events &amp; Experiences</h1>
        <p className="hero-subtitle">
          Discover curated conferences, live concerts, intimate workshops, and cultural gatherings.
          Reserve your seat in moments with a verified <span className="mono">EVT-XXXXXX</span> pass.
        </p>

        <div className="unified-search-card">
          <div className="unified-search-left">
            <span className="unified-search-icon" aria-hidden="true">
              <svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2" strokeLinecap="round" strokeLinejoin="round">
                <circle cx="11" cy="11" r="8" />
                <line x1="21" y1="21" x2="16.65" y2="16.65" />
              </svg>
            </span>
            <input
              type="search"
              className="unified-search-input"
              placeholder="Search events by title, venue, or keyword..."
              value={searchQuery}
              onChange={(e) => setSearchQuery(e.target.value)}
              aria-label="Search events by title, venue, or keyword"
            />
          </div>

          <form onSubmit={handleLookupSubmit} className="unified-search-right">
            <label htmlFor="inline-ticket-lookup" className="unified-lookup-label">
              Already Booked?
            </label>
            <input
              id="inline-ticket-lookup"
              type="text"
              className="unified-lookup-input"
              placeholder="EVT-XXXXXX"
              value={ticketCode}
              onChange={(e) => setTicketCode(e.target.value.toUpperCase())}
              aria-label="Enter Ticket Code"
            />
            <button type="submit" className="heritage-btn heritage-btn-emerald unified-lookup-btn">
              Find →
            </button>
          </form>
        </div>

        <div className="category-tabs" role="tablist" aria-label="Event categories">
          {CATEGORY_TABS.map((category) => (
            <button
              key={category}
              type="button"
              role="tab"
              aria-selected={activeCategory === category}
              onClick={() => setActiveCategory(category)}
              className={`category-tab${activeCategory === category ? ' active' : ''}`}
            >
              {category}
            </button>
          ))}
        </div>
      </section>

      {error && (
        <div className="alert-box alert-error" style={{ marginBottom: 20 }}>
          {error}
        </div>
      )}

      {loading ? (
        <div className="heritage-card" style={{ padding: 40, textAlign: 'center', color: 'var(--ink-secondary)' }}>
          Loading curated events...
        </div>
      ) : filteredEvents.length === 0 ? (
        <div className="heritage-card" style={{ padding: 44, textAlign: 'center' }}>
          <h2 className="serif" style={{ margin: '0 0 8px', color: 'var(--ink-charcoal)' }}>
            No matching events found
          </h2>
          <p style={{ margin: 0, color: 'var(--ink-secondary)' }}>
            {searchQuery || activeCategory !== 'All'
              ? 'Try clearing your search or selecting another category.'
              : 'No published events are available right now.'}
          </p>
        </div>
      ) : (
        <section className="events-grid" aria-label="Published events">
          {filteredEvents.map((ev) => {
            const soldOut = (ev.availableSeats ?? 0) <= 0;
            const sellingFast = isSellingFast(ev.availableSeats, ev.totalSeats);
            const category = getCategoryMeta(ev.category);

            return (
              <article key={ev.id} className="heritage-card event-card">
                <div>
                  <div className="event-card-top">
                    <span className={`heritage-pill ${category.pillClass}`}>
                      {category.label}
                    </span>
                    <span className="price-tag">{formatCurrency(ev.ticketPrice)}</span>
                  </div>

                  <h2 className="event-title">{ev.title}</h2>

                  <div className="event-meta-row">
                    <svg width="15" height="15" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2" strokeLinecap="round" strokeLinejoin="round" aria-hidden="true">
                      <path d="M21 10c0 7-9 13-9 13s-9-6-9-13a9 9 0 0 1 18 0z" />
                      <circle cx="12" cy="10" r="3" />
                    </svg>
                    <span>
                      {ev.venue}
                      {ev.organizationName ? ` · ${ev.organizationName}` : ''}
                    </span>
                  </div>

                  <div className="event-meta-row">
                    <svg width="15" height="15" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2" strokeLinecap="round" strokeLinejoin="round" aria-hidden="true">
                      <rect x="3" y="4" width="18" height="18" rx="2" ry="2" />
                      <line x1="16" y1="2" x2="16" y2="6" />
                      <line x1="8" y1="2" x2="8" y2="6" />
                      <line x1="3" y1="10" x2="21" y2="10" />
                    </svg>
                    <span>{formatEventDate(ev.eventDate)}</span>
                  </div>

                  {ev.description && <p className="event-desc">{ev.description}</p>}
                </div>

                <div className="event-card-footer">
                  <div className="event-availability-row">
                    <span className="availability-indicator">
                      <span className={`status-dot${soldOut ? ' sold-out' : ''}`} aria-hidden="true" />
                      <span>
                        {ev.availableSeats} / {ev.totalSeats} Seats Available
                      </span>
                    </span>

                    {sellingFast && (
                      <span className="heritage-pill pill-amber">Selling Fast!</span>
                    )}
                    {soldOut && (
                      <span className="heritage-pill pill-crimson">Sold Out</span>
                    )}
                  </div>

                  <button
                    type="button"
                    disabled={soldOut}
                    onClick={() => setSelectedEvent(ev)}
                    className="heritage-btn heritage-btn-emerald heritage-btn-full"
                  >
                    {soldOut ? 'Sold Out' : 'Book Ticket →'}
                  </button>
                </div>
              </article>
            );
          })}
        </section>
      )}

      {selectedEvent && (
        <BookTicketModal
          event={selectedEvent}
          onClose={() => setSelectedEvent(null)}
          onBooked={handleBooked}
        />
      )}
    </main>
  );
}
