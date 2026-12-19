import { useEffect, useState } from 'react';
import { Link, useLocation, useParams } from 'react-router-dom';
import { api } from '../api';
import { useAuth } from '../auth/AuthContext';
import { formatPay, formatShift, timeAgo, initials, categoryIcon } from '../utils';
import { StatusBadge } from './MyApplications';

const EMPTY_FORM = { phone: '', message: '' };

const ROLE_LABEL = { USER: 'a job seeker', POSTER: 'an employer', ADMIN: 'an administrator' };

export default function JobDetail() {
  const { id } = useParams();
  const location = useLocation();
  const { user, loading: authLoading } = useAuth();

  const [job, setJob] = useState(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  const [existingApplication, setExistingApplication] = useState(null);
  const [profile, setProfile] = useState(null);
  const [form, setForm] = useState(EMPTY_FORM);
  const [fieldErrors, setFieldErrors] = useState({});
  const [formError, setFormError] = useState('');
  const [submitting, setSubmitting] = useState(false);
  const [success, setSuccess] = useState(false);

  useEffect(() => {
    let active = true;
    setLoading(true);
    setError('');
    api
      .job(id)
      .then((data) => active && setJob(data))
      .catch((err) => active && setError(err.message))
      .finally(() => active && setLoading(false));
    return () => {
      active = false;
    };
  }, [id]);

  // A job seeker can only apply once — check whether they already did.
  useEffect(() => {
    let active = true;
    if (authLoading || !user || user.role !== 'USER') {
      setExistingApplication(null);
      return () => {
        active = false;
      };
    }
    api
      .myApplications()
      .then((apps) => {
        if (!active) return;
        const match = apps.find((a) => String(a.jobId) === String(id));
        setExistingApplication(match || null);
      })
      .catch(() => {});
    return () => {
      active = false;
    };
  }, [id, user, authLoading]);

  // Students: load profile so the phone can be prefilled and the form can tell
  // them what part of their profile the employer will see.
  useEffect(() => {
    let active = true;
    if (authLoading || !user || user.role !== 'USER') {
      setProfile(null);
      return () => {
        active = false;
      };
    }
    api
      .profile()
      .then((data) => {
        if (!active) return;
        setProfile(data);
        setForm((prev) => (prev.phone ? prev : { ...prev, phone: data.phone || '' }));
      })
      .catch(() => {});
    return () => {
      active = false;
    };
  }, [user, authLoading]);

  function update(e) {
    setForm((prev) => ({ ...prev, [e.target.name]: e.target.value }));
  }

  async function submit(e) {
    e.preventDefault();
    setSubmitting(true);
    setFormError('');
    setFieldErrors({});
    try {
      const application = await api.apply(id, form);
      setExistingApplication(application);
      setSuccess(true);
    } catch (err) {
      setFormError(
        err.code === 'FORBIDDEN'
          ? `This page is signed in as ${
              ROLE_LABEL[err.role] || 'another account'
            }. Only job-seeker accounts can apply — log out and sign in as a student.`
          : err.message
      );
      setFieldErrors(err.fieldErrors || {});
    } finally {
      setSubmitting(false);
    }
  }

  if (loading || authLoading) {
    return (
      <div className="container narrow">
        <div className="skeleton skeleton-line w40" />
        <div className="skeleton skeleton-block" />
      </div>
    );
  }

  if (error) {
    return (
      <div className="container narrow">
        <div className="alert alert-error">{error}</div>
        <Link to="/" className="btn btn-secondary">
          ← Back to jobs
        </Link>
      </div>
    );
  }

  const isOwner = user && job.posterId && user.id === job.posterId;
  const canManage = user && (user.role === 'ADMIN' || (user.role === 'POSTER' && isOwner));

  return (
    <div className="container detail-wrap">
      <Link to="/" className="back-link">
        ← All jobs
      </Link>

      <div className="detail-grid">
        <article className="card detail-main">
          <div className="detail-head">
            <div className="avatar avatar-lg">{initials(job.company)}</div>
            <div>
              <h1>{job.title}</h1>
              <p className="muted">
                {job.company} · {job.city}
                {job.location ? `, ${job.location}` : ''}
              </p>
              {job.posterName && <p className="muted small">Posted by {job.posterName}</p>}
            </div>
          </div>

          <div className="pay-big">{formatPay(job)}</div>

          <div className="tags">
            <span className="tag">
              {categoryIcon(job.category)} {job.category}
            </span>
            <span className="tag">🕒 {formatShift(job.shift)}</span>
            <span className="tag">
              ⏱ {job.hoursPerWeek ? `${job.hoursPerWeek} hrs/week` : 'Flexible hours'}
            </span>
            <span className="tag">🕓 Posted {timeAgo(job.postedAt)}</span>
          </div>

          <section className="detail-section">
            <h2>About this job</h2>
            <p className="pre-line">{job.description}</p>
          </section>

          {(job.contactEmail || job.contactPhone) && (
            <section className="detail-section">
              <h2>Contact</h2>
              <ul className="contact-list">
                {job.contactEmail && <li>✉️ {job.contactEmail}</li>}
                {job.contactPhone && <li>📞 {job.contactPhone}</li>}
              </ul>
            </section>
          )}
        </article>

        <aside className="card apply-card">
          {canManage ? (
            <div className="aside-note">
              <h2>{isOwner ? 'Your job post' : 'Admin view'}</h2>
              <p className="muted small">
                {isOwner
                  ? 'Review the people who applied to this listing.'
                  : 'You are viewing this listing as an administrator.'}
              </p>
              <Link to={`/jobs/${job.id}/applicants`} className="btn btn-primary btn-block">
                View applicants
              </Link>
              {isOwner && (
                <Link to="/poster" className="btn btn-secondary btn-block">
                  All my posts
                </Link>
              )}
            </div>
          ) : success || existingApplication ? (
            <div className="success-box">
              <div className="success-emoji">✅</div>
              <h2>{success ? 'Application sent!' : 'You already applied'}</h2>
              <p className="muted">
                {success
                  ? `The employer will reach out to you at ${user?.email} if you're a good fit.`
                  : 'Your application for this job is on file.'}
              </p>
              {existingApplication?.status && (
                <p className="applied-status">
                  Status: <StatusBadge status={existingApplication.status} />
                </p>
              )}
              <Link to="/applications" className="btn btn-secondary btn-block">
                My applications
              </Link>
              <Link to="/" className="btn btn-primary btn-block">
                Browse more jobs
              </Link>
            </div>
          ) : !user ? (
            <div className="aside-note">
              <h2>Apply for this job</h2>
              <p className="muted small">
                Log in to apply. Your application is linked to your account so you can track its
                status.
              </p>
              <Link
                to="/login"
                state={{ from: location.pathname }}
                className="btn btn-primary btn-block"
              >
                Log in to apply
              </Link>
              <p className="auth-switch muted small">
                New here? <Link to="/register">Create an account</Link>
              </p>
            </div>
          ) : user.role !== 'USER' ? (
            <div className="aside-note">
              <h2>Looking for work?</h2>
              <p className="muted small">
                You&apos;re signed in as {user.role === 'POSTER' ? 'an employer' : 'an admin'}.
                Applications are only accepted from job-seeker accounts.
              </p>
              <Link to="/poster" className="btn btn-secondary btn-block">
                Go to my posts
              </Link>
            </div>
          ) : (
            <>
              <h2>Apply for this job</h2>
              <p className="muted small">
                Applying as <strong>{user.name}</strong> ({user.email}).
              </p>

              {formError && <div className="alert alert-error">{formError}</div>}

              <div className="apply-profile-note">
                <p className="muted small">
                  {profile && (profile.skills || profile.certificates?.length)
                    ? `The employer will also see your profile${
                        profile.certificates?.length
                          ? ` and ${profile.certificates.length} certificate${
                              profile.certificates.length === 1 ? '' : 's'
                            }`
                          : ''
                      }.`
                    : 'Add skills, education and certificates in your profile so employers know what you can do.'}{' '}
                  <Link to="/profile">Edit profile</Link>
                </p>
              </div>

              <form className="form" onSubmit={submit}>
                <label className="field">
                  <span>Phone</span>
                  <input name="phone" value={form.phone} onChange={update} placeholder="+91 …" />
                  {fieldErrors.phone && <small className="field-error">{fieldErrors.phone}</small>}
                </label>

                <label className="field">
                  <span>Why are you a good fit?</span>
                  <textarea
                    name="message"
                    rows="4"
                    value={form.message}
                    onChange={update}
                    placeholder="Tell the employer a little about yourself (optional)"
                  />
                  {fieldErrors.message && (
                    <small className="field-error">{fieldErrors.message}</small>
                  )}
                </label>

                <button type="submit" className="btn btn-primary btn-block" disabled={submitting}>
                  {submitting ? 'Sending…' : 'Send application'}
                </button>
              </form>
            </>
          )}
        </aside>
      </div>
    </div>
  );
}
