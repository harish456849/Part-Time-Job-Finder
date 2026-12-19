import { useState } from 'react';
import { Link, useLocation, useNavigate } from 'react-router-dom';
import { useAuth } from '../auth/AuthContext';

export const homeForRole = (role) =>
  role === 'ADMIN' ? '/admin' : role === 'POSTER' ? '/poster' : '/';

export default function Login() {
  const { login } = useAuth();
  const navigate = useNavigate();
  const location = useLocation();
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [error, setError] = useState('');
  const [submitting, setSubmitting] = useState(false);

  async function submit(e) {
    e.preventDefault();
    setSubmitting(true);
    setError('');
    try {
      const user = await login(email.trim(), password);
      const from = location.state?.from;
      navigate(from && from !== '/login' ? from : homeForRole(user.role), { replace: true });
    } catch (err) {
      setError(err.message);
    } finally {
      setSubmitting(false);
    }
  }

  return (
    <div className="container narrow auth-wrap">
      <div className="card auth-card">
        <h1>Welcome back</h1>
        <p className="muted">Log in to apply for jobs or manage your postings.</p>

        {error && <div className="alert alert-error">{error}</div>}

        <form className="form" onSubmit={submit}>
          <label className="field">
            <span>Email</span>
            <input type="email" value={email} onChange={(e) => setEmail(e.target.value)}
              placeholder="you@example.com" autoComplete="email" required />
          </label>
          <label className="field">
            <span>Password</span>
            <input type="password" value={password} onChange={(e) => setPassword(e.target.value)}
              placeholder="Your password" autoComplete="current-password" required />
          </label>
          <button type="submit" className="btn btn-primary btn-block" disabled={submitting}>
            {submitting ? 'Logging in…' : 'Log in'}
          </button>
        </form>

        <p className="auth-switch muted">
          New here? <Link to="/register">Create an account</Link>
        </p>
      </div>

      <div className="demo-creds">
        <p className="muted small">Demo accounts</p>
        <code>student@parttime.local / Student@123</code>
        <code>poster@parttime.local / Poster@123</code>
        <code>admin@parttime.local / Admin@123</code>
      </div>
    </div>
  );
}
