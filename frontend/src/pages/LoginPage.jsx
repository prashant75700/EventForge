import { useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import apiClient, { getErrorMessage, setAuth } from '../api/apiClient';
import OtpVerificationCard from '../components/OtpVerificationCard';

export default function LoginPage({ onAuthChange }) {
  const navigate = useNavigate();
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [submitting, setSubmitting] = useState(false);
  const [error, setError] = useState('');
  const [needsVerification, setNeedsVerification] = useState(false);
  const [showOtpStep, setShowOtpStep] = useState(false);

  const handleSubmit = async (e) => {
    e.preventDefault();
    setError('');
    setNeedsVerification(false);
    setSubmitting(true);
    try {
      const { data } = await apiClient.post('/auth/login', {
        email: email.trim(),
        password,
      });
      setAuth(data.token, data.organization);
      if (onAuthChange) onAuthChange();
      navigate('/dashboard');
    } catch (err) {
      const message = getErrorMessage(err, 'Invalid email or password');
      setError(message);
      if (err?.response?.status === 403 || message.toLowerCase().includes('verify your email')) {
        setNeedsVerification(true);
      }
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
        {showOtpStep ? (
          <OtpVerificationCard
            email={email.trim()}
            initialMessage="Enter the 6-digit OTP sent to your email, or click Resend OTP for a fresh code."
            onVerified={handleOtpVerified}
            onBack={() => setShowOtpStep(false)}
            backLabel="← Back to login"
          />
        ) : (
          <div className="heritage-card" style={{ padding: 32 }}>
            <span className="heritage-pill pill-emerald" style={{ marginBottom: 12 }}>
              Organizer Access
            </span>
            <h1
              className="serif"
              style={{ margin: '0 0 8px', fontSize: '1.9rem', color: 'var(--emerald)' }}
            >
              Sign In to Hub
            </h1>
            <p style={{ margin: '0 0 22px', color: 'var(--ink-secondary)' }}>
              Manage your published events, ticket inventory, and attendee rosters.
            </p>

            <form onSubmit={handleSubmit} className="form-grid">
              {error && (
                <div className="alert-box alert-error">
                  <div>{error}</div>
                  {needsVerification && (
                    <button
                      type="button"
                      onClick={() => setShowOtpStep(true)}
                      className="heritage-btn heritage-btn-emerald"
                      style={{ marginTop: 10, padding: '8px 14px', fontSize: '0.88rem' }}
                    >
                      Verify Email with OTP →
                    </button>
                  )}
                </div>
              )}

              <div>
                <label className="heritage-label" htmlFor="loginEmail">
                  Organization Email
                </label>
                <input
                  id="loginEmail"
                  type="email"
                  className="heritage-input"
                  placeholder="hello@studio.com"
                  value={email}
                  onChange={(e) => setEmail(e.target.value)}
                  required
                />
              </div>

              <div>
                <label className="heritage-label" htmlFor="loginPassword">
                  Password
                </label>
                <input
                  id="loginPassword"
                  type="password"
                  className="heritage-input"
                  placeholder="••••••••"
                  value={password}
                  onChange={(e) => setPassword(e.target.value)}
                  required
                />
              </div>

              <button
                type="submit"
                disabled={submitting}
                className="heritage-btn heritage-btn-emerald heritage-btn-full"
                style={{ marginTop: 4 }}
              >
                {submitting ? 'Authenticating...' : 'Login to Dashboard →'}
              </button>
            </form>

            <p style={{ marginTop: 20, marginBottom: 0, fontSize: '0.92rem', color: 'var(--ink-secondary)' }}>
              New organizer?{' '}
              <Link
                to="/signup"
                style={{ fontWeight: 600, color: 'var(--emerald)', textDecoration: 'underline' }}
              >
                Create an organization account
              </Link>
            </p>
          </div>
        )}
      </div>
    </main>
  );
}
