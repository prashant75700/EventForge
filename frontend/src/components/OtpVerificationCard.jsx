import { useState } from 'react';
import apiClient, { getErrorMessage, setAuth } from '../api/apiClient';

export default function OtpVerificationCard({
  email,
  initialMessage = '',
  onVerified,
  onBack,
  backLabel = '← Back',
}) {
  const [otp, setOtp] = useState('');
  const [submitting, setSubmitting] = useState(false);
  const [resending, setResending] = useState(false);
  const [error, setError] = useState('');
  const [info, setInfo] = useState(initialMessage);

  const handleOtpChange = (e) => {
    const digitsOnly = e.target.value.replace(/\D/g, '').slice(0, 6);
    setOtp(digitsOnly);
  };

  const handleVerify = async (e) => {
    e.preventDefault();
    if (otp.length !== 6) {
      setError('Please enter the 6-digit verification code.');
      return;
    }
    setError('');
    setSubmitting(true);
    try {
      const { data } = await apiClient.post('/auth/verify-otp', {
        email: email.trim(),
        otp,
      });
      setAuth(data.token, data.organization);
      if (onVerified) {
        onVerified(data);
      }
    } catch (err) {
      setError(getErrorMessage(err, 'Invalid or expired verification code'));
    } finally {
      setSubmitting(false);
    }
  };

  const handleResend = async () => {
    setError('');
    setInfo('');
    setResending(true);
    try {
      const { data } = await apiClient.post('/auth/resend-otp', {
        email: email.trim(),
      });
      setInfo(data?.message || `A fresh 6-digit code was sent to ${email}.`);
    } catch (err) {
      setError(getErrorMessage(err, 'Could not resend verification code'));
    } finally {
      setResending(false);
    }
  };

  return (
    <div className="heritage-card" style={{ padding: 32 }}>
      <span className="heritage-pill pill-emerald" style={{ marginBottom: 12 }}>
        Email Verification
      </span>
      <h1
        className="serif"
        style={{ margin: '0 0 8px', fontSize: '1.9rem', color: 'var(--emerald)' }}
      >
        Enter 6-Digit OTP
      </h1>
      <p style={{ margin: '0 0 22px', color: 'var(--ink-secondary)' }}>
        We sent a 6-digit verification code to <strong>{email}</strong>. It expires in 10 minutes.
      </p>

      <form onSubmit={handleVerify} className="form-grid">
        {info && (
          <div
            className="alert-box"
            style={{
              backgroundColor: 'rgba(6, 78, 59, 0.08)',
              borderColor: 'rgba(6, 78, 59, 0.25)',
              color: 'var(--emerald)',
            }}
          >
            {info}
          </div>
        )}
        {error && <div className="alert-box alert-error">{error}</div>}

        <div>
          <label className="heritage-label" htmlFor="otpCode">
            6-Digit Verification Code
          </label>
          <input
            id="otpCode"
            type="text"
            inputMode="numeric"
            autoComplete="one-time-code"
            className="heritage-input"
            placeholder="123456"
            value={otp}
            onChange={handleOtpChange}
            required
            minLength={6}
            maxLength={6}
            style={{
              letterSpacing: '0.35em',
              fontSize: '1.35rem',
              fontWeight: 700,
              textAlign: 'center',
              fontFamily: 'monospace',
            }}
          />
        </div>

        <button
          type="submit"
          disabled={submitting || otp.length !== 6}
          className="heritage-btn heritage-btn-emerald heritage-btn-full"
          style={{ marginTop: 4 }}
        >
          {submitting ? 'Verifying Code...' : 'Verify & Open Dashboard →'}
        </button>

        <div
          style={{
            display: 'flex',
            justifyContent: 'space-between',
            alignItems: 'center',
            gap: 12,
            marginTop: 6,
          }}
        >
          <button
            type="button"
            onClick={handleResend}
            disabled={resending}
            className="heritage-btn"
            style={{
              background: 'transparent',
              border: '1px solid var(--border-stone, #d6cfc2)',
              color: 'var(--emerald)',
              padding: '8px 14px',
            }}
          >
            {resending ? 'Sending...' : 'Resend OTP'}
          </button>

          {onBack && (
            <button
              type="button"
              onClick={onBack}
              style={{
                background: 'none',
                border: 'none',
                color: 'var(--ink-secondary)',
                cursor: 'pointer',
                fontSize: '0.9rem',
                textDecoration: 'underline',
              }}
            >
              {backLabel}
            </button>
          )}
        </div>
      </form>
    </div>
  );
}
