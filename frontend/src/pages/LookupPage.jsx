import { useEffect, useState } from 'react';
import { useSearchParams } from 'react-router-dom';
import apiClient, { getErrorMessage } from '../api/apiClient';
import TicketStub from '../components/TicketStub';

export default function LookupPage() {
  const [searchParams, setSearchParams] = useSearchParams();
  const urlCode = searchParams.get('code') || '';
  const [prevUrlCode, setPrevUrlCode] = useState(urlCode);
  const [codeInput, setCodeInput] = useState(urlCode);
  const [booking, setBooking] = useState(null);
  const [loading, setLoading] = useState(Boolean(urlCode));
  const [error, setError] = useState('');

  if (urlCode !== prevUrlCode) {
    setPrevUrlCode(urlCode);
    setCodeInput(urlCode);
    if (urlCode) {
      setLoading(true);
      setError('');
      setBooking(null);
    } else {
      setLoading(false);
    }
  }

  useEffect(() => {
    if (!urlCode) return;
    let active = true;
    const cleaned = urlCode.trim().toUpperCase();
    apiClient
      .get(`/bookings/${encodeURIComponent(cleaned)}`)
      .then(({ data }) => {
        if (active) {
          setBooking(data);
          setError('');
        }
      })
      .catch((err) => {
        if (active) {
          setBooking(null);
          setError(getErrorMessage(err, `No ticket found for code ${cleaned}`));
        }
      })
      .finally(() => {
        if (active) setLoading(false);
      });
    return () => {
      active = false;
    };
  }, [urlCode]);

  const handleSubmit = (e) => {
    e.preventDefault();
    const cleaned = codeInput.trim().toUpperCase();
    if (!cleaned) return;
    setLoading(true);
    setError('');
    setBooking(null);
    setSearchParams({ code: cleaned });
  };

  return (
    <main className="container" style={{ maxWidth: 760, paddingTop: 40 }}>
      <section className="heritage-card" style={{ padding: 30, marginBottom: 28 }}>
        <span className="heritage-pill pill-emerald" style={{ marginBottom: 12 }}>
          Ticket Verification
        </span>
        <h1
          className="serif"
          style={{
            margin: '0 0 8px',
            fontSize: '2rem',
            color: 'var(--emerald)',
            letterSpacing: '-0.01em',
          }}
        >
          Lookup Your Boarding Pass
        </h1>
        <p style={{ margin: '0 0 22px', color: 'var(--ink-secondary)' }}>
          Enter your <span className="mono">EVT-XXXXXX</span> booking code to retrieve your
          verified event pass.
        </p>

        <form onSubmit={handleSubmit} className="lookup-form-row">
          <div className="lookup-input-wrap">
            <input
              type="text"
              className="heritage-input mono"
              placeholder="EVT-XXXXXX"
              value={codeInput}
              onChange={(e) => setCodeInput(e.target.value.toUpperCase())}
              aria-label="Booking code"
              required
            />
          </div>
          <button
            type="submit"
            disabled={loading}
            className="heritage-btn heritage-btn-emerald"
          >
            {loading ? 'Searching...' : 'Verify Pass →'}
          </button>
        </form>
      </section>

      {error && (
        <div className="alert-box alert-error" style={{ marginBottom: 20 }}>
          {error}
        </div>
      )}

      {booking && <TicketStub booking={booking} subtitle="VERIFIED BOARDING PASS" />}
    </main>
  );
}
