import { NavLink, Link, useNavigate } from 'react-router-dom';
import { clearAuth, getOrganization, getToken } from '../api/apiClient';

export default function Navbar({ onAuthChange }) {
  const navigate = useNavigate();
  const isAuthenticated = Boolean(getToken());
  const organization = getOrganization();

  const handleLogout = () => {
    clearAuth();
    if (onAuthChange) onAuthChange();
    navigate('/');
  };

  return (
    <header className="navbar-wrap">
      <nav className="navbar" aria-label="Primary navigation">
        <Link to="/" className="brand-wordmark">
          <svg
            width="28"
            height="28"
            viewBox="0 0 32 32"
            fill="none"
            xmlns="http://www.w3.org/2000/svg"
            aria-hidden="true"
          >
            <path
              d="M3 9.5C3 8.11929 4.11929 7 5.5 7H26.5C27.8807 7 29 8.11929 29 9.5V12.75C27.2051 12.75 25.75 14.2051 25.75 16C25.75 17.7949 27.2051 19.25 29 19.25V22.5C29 23.8807 27.8807 25 26.5 25H5.5C4.11929 25 3 23.8807 3 22.5V19.25C4.79493 19.25 6.25 17.7949 6.25 16C6.25 14.2051 4.79493 12.75 3 12.75V9.5Z"
              fill="#D97706"
            />
            <line
              x1="11.5"
              y1="10"
              x2="11.5"
              y2="22"
              stroke="#FEF3C7"
              strokeWidth="1.5"
              strokeDasharray="2.5 2.5"
              strokeLinecap="round"
            />
            <circle cx="19.5" cy="16" r="2.75" fill="#FAF7F0" />
          </svg>
          <span>EVENTFORGE</span>
        </Link>

        <div className="nav-links">
          <NavLink
            to="/"
            end
            className={({ isActive }) => `nav-link${isActive ? ' active' : ''}`}
          >
            Discover Events
          </NavLink>
          <NavLink
            to="/lookup"
            className={({ isActive }) => `nav-link${isActive ? ' active' : ''}`}
          >
            Lookup Ticket
          </NavLink>
          <NavLink
            to="/dashboard"
            className={({ isActive }) => `nav-link${isActive ? ' active' : ''}`}
          >
            Organizer Hub
          </NavLink>

          {isAuthenticated ? (
            <button
              type="button"
              onClick={handleLogout}
              className="heritage-btn heritage-btn-emerald nav-cta"
              title={organization?.name ? `Signed in as ${organization.name}` : 'Logout'}
            >
              Logout{organization?.name ? ` (${organization.name.split(' ')[0]})` : ''}
            </button>
          ) : (
            <Link to="/signup" className="heritage-btn heritage-btn-emerald nav-cta">
              Join as Organizer
            </Link>
          )}
        </div>
      </nav>
    </header>
  );
}
