import { useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { useAuth } from '../auth/AuthContext';
import { homeForRole } from './Login';

export default function Register() {
  const { register } = useAuth();
  const navigate = useNavigate();
  const [form, setForm] = useState({ name: '', email: '', password: '', role: 'USER' });
  const [error, setError] = useState('');
  const [fieldErrors, setFieldErrors] = useState({});
  const [submitting, setSubmitting] = useState(false);

  function update(e) {
    setForm((prev) => ({ ...prev, [e.target.name]: e.target.value }));
  }

  async function submit(e) {
    e.preventDefault();
    setSubmitting(true);
    setError('');
    setFieldErrors({});
    try {
      const user = await register(form);
      navigate(homeForRole(user.role), { replace: true });
    } catch (err) {
      setError(err.message);
      setFieldErrors(err.fieldErrors || {});
    } finally {
      setSubmitting(false);
    }
  }

  return (
    <div className="container narrow auth-wrap">
      <div className="card auth-card">
        <h1>Create your account</h1>
        <p className="muted">Choose how you want to use PartTime.</p>

        {error && <div className="alert alert-error">{error}</div>}

        <form className="form" onSubmit={submit}>
          <label className="field">
            <span>Full name / business name</span>
            <input name="name" value={form.name} onChange={update} placeholder="e.g. Aarav Sharma" required />
            {fieldErrors.name && <small className="field-error">{fieldErrors.name}</small>}
          </label>

          <label className="field">
            <span>Email</span>
            <input name="email" type="email" value={form.email} onChange={update}
              placeholder="you@example.com" autoComplete="email" required />
            {fieldErrors.email && <small className="field-error">{fieldErrors.email}</small>}
          </label>

          <label className="field">
            <span>Password</span>
            <input name="password" type="password" value={form.password} onChange={update}
              placeholder="At least 8 characters" autoComplete="new-password" required />
            {fieldErrors.password && <small className="field-error">{fieldErrors.password}</small>}
          </label>

          <div className="role-choice">
            <label className={`role-option ${form.role === 'USER' ? 'role-option-active' : ''}`}>
              <input type="radio" name="role" value="USER" checked={form.role === 'USER'}
                onChange={update} />
              <span className="role-emoji">🎓</span>
              <strong>I&apos;m looking for work</strong>
              <small className="muted">Browse and apply for part-time jobs</small>
            </label>
            <label className={`role-option ${form.role === 'POSTER' ? 'role-option-active' : ''}`}>
              <input type="radio" name="role" value="POSTER" checked={form.role === 'POSTER'}
                onChange={update} />
              <span className="role-emoji">🏪</span>
              <strong>I&apos;m hiring</strong>
              <small className="muted">Post jobs and review applicants</small>
            </label>
          </div>

          <button type="submit" className="btn btn-primary btn-block" disabled={submitting}>
            {submitting ? 'Creating account…' : 'Create account'}
          </button>
        </form>

        <p className="auth-switch muted">
          Already have an account? <Link to="/login">Log in</Link>
        </p>
      </div>
    </div>
  );
}
