import { Link, NavLink, useNavigate } from 'react-router-dom';
import { useAuth } from '../auth/AuthContext';
import { initials } from '../utils';

export default function Layout({ children }) {
  const { user, loading, logout } = useAuth();
  const navigate = useNavigate();

  function handleLogout() {
    logout();
    navigate('/', { replace: true });
  }

  return (
    <>
      <header className="nav">
        <div className="container nav-inner">
          <Link to="/" className="brand">
            <span className="brand-mark">P</span>
            <span>PartTime</span>
          </Link>

          <nav className="nav-links">
            <NavLink to="/" end className="nav-link">
              Browse jobs
            </NavLink>

            {!loading && user?.role === 'USER' && (
              <>
                <NavLink to="/profile" className="nav-link">
                  My profile
                </NavLink>
                <NavLink to="/applications" className="nav-link">
                  My applications
                </NavLink>
              </>
            )}

            {!loading && (user?.role === 'POSTER' || user?.role === 'ADMIN') && (
              <NavLink to="/poster" className="nav-link">
                My posts
              </NavLink>
            )}

            {!loading && user?.role === 'ADMIN' && (
              <NavLink to="/admin" className="nav-link">
                Admin
              </NavLink>
            )}

            {!loading && (user?.role === 'POSTER' || user?.role === 'ADMIN') && (
              <NavLink to="/post" className="btn btn-sm btn-primary">
                Post a job
              </NavLink>
            )}

            {!loading && !user && (
              <>
                <NavLink to="/login" className="nav-link">
                  Log in
                </NavLink>
                <NavLink to="/register" className="btn btn-sm btn-primary">
                  Sign up
                </NavLink>
              </>
            )}

            {!loading && user && (
              <div className="nav-user">
                <span className="nav-avatar" title={user.name}>
                  {initials(user.name)}
                </span>
                <span className="nav-user-meta">
                  <strong>{user.name}</strong>
                  <small className="muted">{user.role}</small>
                </span>
                <button type="button" className="btn btn-sm btn-secondary" onClick={handleLogout}>
                  Log out
                </button>
              </div>
            )}
          </nav>
        </div>
      </header>

      <main className="main">{children}</main>

      <footer className="footer">
        <div className="container footer-inner">
          <span>© {new Date().getFullYear()} PartTime</span>
          <span className="muted small">Built for students and hustlers.</span>
        </div>
      </footer>
    </>
  );
}
