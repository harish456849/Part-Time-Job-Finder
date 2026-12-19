import { useEffect, useState } from 'react';
import { Link, useParams } from 'react-router-dom';
import { api } from '../api';
import { timeAgo, initials } from '../utils';
import { StatusBadge } from './MyApplications';
import ApplicantDetails from '../components/ApplicantDetails';

const STATUSES = ['PENDING', 'SHORTLISTED', 'ACCEPTED', 'REJECTED'];

export default function JobApplicants() {
  const { id } = useParams();
  const [job, setJob] = useState(null);
  const [applications, setApplications] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [savingId, setSavingId] = useState(null);
  const [expandedId, setExpandedId] = useState(null);

  useEffect(() => {
    let active = true;
    Promise.all([api.job(id), api.jobApplications(id)])
      .then(([jobData, apps]) => {
        if (!active) return;
        setJob(jobData);
        setApplications(apps);
      })
      .catch((err) => active && setError(err.message))
      .finally(() => active && setLoading(false));
    return () => {
      active = false;
    };
  }, [id]);

  async function changeStatus(application, status) {
    setSavingId(application.id);
    setError('');
    try {
      const updated = await api.updateApplicationStatus(application.id, status);
      setApplications((prev) => prev.map((a) => (a.id === updated.id ? updated : a)));
    } catch (err) {
      setError(err.message);
    } finally {
      setSavingId(null);
    }
  }

  return (
    <div className="container dash">
      <Link to="/poster" className="back-link">← My job posts</Link>

      <div className="dash-head">
        <div>
          <h1>{job ? `Applicants for “${job.title}”` : 'Applicants'}</h1>
          <p className="muted">
            {applications.length} applicant{applications.length === 1 ? '' : 's'}
          </p>
        </div>
      </div>

      {error && <div className="alert alert-error">{error}</div>}

      {loading ? (
        <p className="muted">Loading…</p>
      ) : applications.length === 0 ? (
        <div className="empty">
          <div className="empty-emoji">📬</div>
          <h3>No applicants yet</h3>
          <p className="muted">Share your listing to attract candidates.</p>
        </div>
      ) : (
        <div className="stack">
          {applications.map((app) => (
            <div key={app.id} className="card applicant-card">
              <div className="applicant-head">
                <div className="avatar">{initials(app.applicantName)}</div>
                <div className="applicant-id">
                  <h3>{app.applicantName}</h3>
                  <p className="muted small">
                    ✉️ {app.email}{app.phone ? ` · 📞 ${app.phone}` : ''}
                  </p>
                  <p className="muted small">Applied {timeAgo(app.appliedAt)}</p>
                </div>
                <StatusBadge status={app.status} />
              </div>

              {app.message && <p className="application-message">{app.message}</p>}

              {expandedId === app.id && <ApplicantDetails application={app} />}

              <div className="applicant-actions">
                <button
                  type="button"
                  className="btn btn-secondary btn-sm"
                  onClick={() => setExpandedId(expandedId === app.id ? null : app.id)}
                >
                  {expandedId === app.id ? 'Hide details' : 'View details'}
                </button>
                <label className="inline-field">
                  <span>Status</span>
                  <select
                    value={app.status}
                    disabled={savingId === app.id}
                    onChange={(e) => changeStatus(app, e.target.value)}
                  >
                    {STATUSES.map((s) => (
                      <option key={s} value={s}>{s}</option>
                    ))}
                  </select>
                </label>
                <a className="btn btn-secondary btn-sm" href={`mailto:${app.email}`}>
                  Email candidate
                </a>
              </div>
            </div>
          ))}
        </div>
      )}
    </div>
  );
}
