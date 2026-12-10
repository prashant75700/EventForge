import { useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import apiClient, { getErrorMessage } from '../api/apiClient';
import OtpVerificationCard from '../components/OtpVerificationCard';

export default function SignupPage({ onAuthChange }) {
  const navigate = useNavigate();
  const [name, setName] = useState('');
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [phone, setPhone] = useState('');
  const [description, setDescription] = useState('');
  const [submitting, setSubmitting] = useState(false);
  const [error, setError] = useState('');
  const [otpEmail, setOtpEmail] = useState('');
  const [otpMessage, setOtpMessage] = useState('');

  const handleSubmit = async (e) => {
    e.preventDefault();
    setError('');
    setSubmitting(true);
    try {
      const { data } = await apiClient.post('/auth/signup', {
        name: name.trim(),
        email: email.trim(),
        password,
        phone: phone.trim() || null,
        description: description.trim() || null,
      });
      setOtpEmail(data?.email || email.trim());
      setOtpMessage(data?.message || '');
    } catch (err) {
      setError(getErrorMessage(err, 'Could not create organization account'));
    } finally {
      setSubmitting(false);
    }
  };

  const handleOtpVerified = () => {
    if (onAuthChange) onAuthChange();
    navigate('/dashboard');
  };

  return (
    <main className="container">
      <div className="auth-wrap">
        {otpEmail ? (
          <OtpVerificationCard
            email={otpEmail}
            initialMessage={otpMessage}
            onVerified={handleOtpVerified}
            onBack={() => {
              setOtpEmail('');
              setOtpMessage('');
            }}
            backLabel="← Edit signup details"
          />
        ) : (
          <div className="heritage-card" style={{ padding: 32 }}>
            <span className="heritage-pill pill-amber" style={{ marginBottom: 12 }}>
              Join as Organizer
            </span>
            <h1
              className="serif"
              style={{ margin: '0 0 8px', fontSize: '1.9rem', color: 'var(--emerald)' }}
            >
              Create Organizer Account
            </h1>
            <p style={{ margin: '0 0 22px', color: 'var(--ink-secondary)' }}>
              Launch curated events, issue tickets, and track live attendance in one place.
            </p>

            <form onSubmit={handleSubmit} className="form-grid">
              {error && <div className="alert-box alert-error">{error}</div>}

              <div>
                <label className="heritage-label" htmlFor="orgName">
                  Organization Name
                </label>
                <input
                  id="orgName"
                  type="text"
                  className="heritage-input"
                  placeholder="Heritage Stage Collective"
                  value={name}
                  onChange={(e) => setName(e.target.value)}
                  required
                  maxLength={150}
                />
              </div>

              <div>
                <label className="heritage-label" htmlFor="orgEmail">
                  Email Address
                </label>
                <input
                  id="orgEmail"
                  type="email"
                  className="heritage-input"
                  placeholder="events@heritagestage.io"
                  value={email}
                  onChange={(e) => setEmail(e.target.value)}
                  required
                  maxLength={255}
                />
              </div>

              <div className="form-row-2">
                <div>
                  <label className="heritage-label" htmlFor="orgPassword">
                    Password (Min 8 chars)
                  </label>
                  <input
                    id="orgPassword"
                    type="password"
                    className="heritage-input"
                    placeholder="••••••••"
                    value={password}
                    onChange={(e) => setPassword(e.target.value)}
                    required
                    minLength={8}
                    maxLength={100}
                  />
                </div>

                <div>
                  <label className="heritage-label" htmlFor="orgPhone">
                    Phone (Optional)
                  </label>
                  <input
                    id="orgPhone"
                    type="tel"
                    className="heritage-input"
                    placeholder="+91 98765 43210"
                    value={phone}
                    onChange={(e) => setPhone(e.target.value)}
                    maxLength={30}
                  />
                </div>
              </div>

              <div>
                <label className="heritage-label" htmlFor="orgDesc">
                  About Organization (Optional)
                </label>
                <textarea
                  id="orgDesc"
                  rows={2}
                  className="heritage-input"
                  placeholder="Curating live music nights & design conferences."
                  value={description}
                  onChange={(e) => setDescription(e.target.value)}
                />
              </div>

              <button
                type="submit"
                disabled={submitting}
                className="heritage-btn heritage-btn-emerald heritage-btn-full"
                style={{ marginTop: 4 }}
              >
                {submitting ? 'Creating Account...' : 'Create Organizer Hub →'}
              </button>
            </form>

            <p style={{ marginTop: 20, marginBottom: 0, fontSize: '0.92rem', color: 'var(--ink-secondary)' }}>
              Already registered?{' '}
              <Link
                to="/login"
                style={{ fontWeight: 600, color: 'var(--emerald)', textDecoration: 'underline' }}
              >
                Sign in here
              </Link>
            </p>
          </div>
        )}
      </div>
    </main>
  );
}
