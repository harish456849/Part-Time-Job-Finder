import { useEffect, useState } from 'react';
import { useNavigate, Link } from 'react-router-dom';
import { api } from '../api';
import { useAuth } from '../auth/AuthContext';

const INITIAL = {
  title: '',
  company: '',
  category: '',
  description: '',
  city: '',
  location: '',
  payAmount: '',
  payType: 'HOURLY',
  hoursPerWeek: '',
  shift: 'FLEXIBLE',
  contactEmail: '',
  contactPhone: '',
};

export default function PostJob() {
  const navigate = useNavigate();
  const { user } = useAuth();
  const [form, setForm] = useState(() => ({
    ...INITIAL,
    contactEmail: user?.email || '',
    contactPhone: '',
  }));
  const [meta, setMeta] = useState({ categories: [], cities: [] });
  const [fieldErrors, setFieldErrors] = useState({});
  const [error, setError] = useState('');
  const [submitting, setSubmitting] = useState(false);

  useEffect(() => {
    api.meta().then(setMeta).catch(() => {});
  }, []);

  function update(e) {
    setForm((prev) => ({ ...prev, [e.target.name]: e.target.value }));
  }

  async function submit(e) {
    e.preventDefault();
    setSubmitting(true);
    setError('');
    setFieldErrors({});
    try {
      const payload = {
        ...form,
        payAmount: Number(form.payAmount),
        hoursPerWeek: form.hoursPerWeek ? Number(form.hoursPerWeek) : null,
        location: form.location || null,
        contactEmail: form.contactEmail || null,
        contactPhone: form.contactPhone || null,
      };
      const job = await api.createJob(payload);
      navigate(`/jobs/${job.id}`);
    } catch (err) {
      setError(err.message);
      setFieldErrors(err.fieldErrors || {});
    } finally {
      setSubmitting(false);
    }
  }

  function err(name) {
    return fieldErrors[name] ? <small className="field-error">{fieldErrors[name]}</small> : null;
  }

  return (
    <div className="container narrow">
      <Link to="/" className="back-link">
        ← All jobs
      </Link>

      <div className="card post-card">
        <h1>Post a part-time job</h1>
        <p className="muted">
          Reach students and job-seekers near you. Fill in the details below — it's free.
        </p>

        {error && <div className="alert alert-error">{error}</div>}

        <form className="form" onSubmit={submit}>
          <div className="form-row">
            <label className="field">
              <span>Job title *</span>
              <input name="title" value={form.title} onChange={update} required
                placeholder="e.g. Weekend Cafe Server" />
              {err('title')}
            </label>

            <label className="field">
              <span>Company / business *</span>
              <input name="company" value={form.company} onChange={update} required
                placeholder="e.g. Third Wave Coffee" />
              {err('company')}
            </label>
          </div>

          <div className="form-row">
            <label className="field">
              <span>Category *</span>
              <input name="category" value={form.category} onChange={update} required
                list="category-options" placeholder="e.g. Food & Beverage" />
              <datalist id="category-options">
                {(meta.categories || []).map((c) => (
                  <option key={c} value={c} />
                ))}
              </datalist>
              {err('category')}
            </label>

            <label className="field">
              <span>City *</span>
              <input name="city" value={form.city} onChange={update} required
                list="city-options" placeholder="e.g. Bengaluru" />
              <datalist id="city-options">
                {(meta.cities || []).map((c) => (
                  <option key={c} value={c} />
                ))}
              </datalist>
              {err('city')}
            </label>
          </div>

          <label className="field">
            <span>Area / locality</span>
            <input name="location" value={form.location} onChange={update}
              placeholder="e.g. Koramangala" />
          </label>

          <label className="field">
            <span>Description *</span>
            <textarea name="description" rows="5" value={form.description} onChange={update} required
              placeholder="Describe the role, timings, requirements and perks…" />
            {err('description')}
          </label>

          <div className="form-row">
            <label className="field">
              <span>Pay amount (₹) *</span>
              <input name="payAmount" type="number" min="1" step="0.01" value={form.payAmount}
                onChange={update} required placeholder="e.g. 150" />
              {err('payAmount')}
            </label>

            <label className="field">
              <span>Pay type *</span>
              <select name="payType" value={form.payType} onChange={update}>
                <option value="HOURLY">Per hour</option>
                <option value="DAILY">Per day</option>
                <option value="WEEKLY">Per week</option>
                <option value="MONTHLY">Per month</option>
                <option value="FIXED">Fixed total</option>
              </select>
            </label>
          </div>

          <div className="form-row">
            <label className="field">
              <span>Hours per week</span>
              <input name="hoursPerWeek" type="number" min="1" max="168" value={form.hoursPerWeek}
                onChange={update} placeholder="e.g. 20" />
              {err('hoursPerWeek')}
            </label>

            <label className="field">
              <span>Shift</span>
              <select name="shift" value={form.shift} onChange={update}>
                <option value="FLEXIBLE">Flexible</option>
                <option value="MORNING">Morning</option>
                <option value="AFTERNOON">Afternoon</option>
                <option value="EVENING">Evening</option>
                <option value="NIGHT">Night</option>
              </select>
            </label>
          </div>

          <div className="form-row">
            <label className="field">
              <span>Contact email</span>
              <input name="contactEmail" type="email" value={form.contactEmail} onChange={update}
                placeholder="hiring@company.com" />
              {err('contactEmail')}
            </label>

            <label className="field">
              <span>Contact phone</span>
              <input name="contactPhone" value={form.contactPhone} onChange={update}
                placeholder="+91 …" />
            </label>
          </div>

          <button type="submit" className="btn btn-primary btn-block" disabled={submitting}>
            {submitting ? 'Publishing…' : 'Publish job'}
          </button>
        </form>
      </div>
    </div>
  );
}
