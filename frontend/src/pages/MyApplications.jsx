import { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { api } from '../api';
import { timeAgo } from '../utils';

export function StatusBadge({ status }) {
  const tone =
    status === 'ACCEPTED' ? 'good' : status === 'REJECTED' ? 'bad' : status === 'SHORTLISTED' ? 'warn' : 'muted';
  return <span className={`status-badge status-${tone}`}>{status}</span>;
}

export default function MyApplications() {
  const [applications, setApplications] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  useEffect(() => {
    let active = true;
    api
      .myApplications()
      .then((data) => active && setApplications(data))
      .catch((err) => active && setError(err.message))
      .finally(() => active && setLoading(false));
    return () => {
      active = false;
    };
  }, []);

  return (
    <div className="container dash">
      <div className="dash-head">
        <div>
          <h1>My applications</h1>
          <p className="muted">Track the jobs you&apos;ve applied to.</p>
        </div>
        <Link to="/" className="btn btn-secondary btn-sm">
          Browse jobs
        </Link>
      </div>

      {error && <div className="alert alert-error">{error}</div>}

      {loading ? (
        <p className="muted">Loading…</p>
      ) : applications.length === 0 ? (
        <div className="empty">
          <div className="empty-emoji">📭</div>
          <h3>No applications yet</h3>
          <p className="muted">Find a job you like and apply in a minute.</p>
          <Link to="/" className="btn btn-primary">Browse jobs</Link>
        </div>
      ) : (
        <div className="stack">
          {applications.map((app) => (
            <div key={app.id} className="application-row card">
              <div className="application-main">
                <h3>
                  <Link to={`/jobs/${app.jobId}`}>{app.jobTitle}</Link>
                </h3>
                <p className="muted small">{app.jobCompany}</p>
                {app.message && <p className="application-message">“{app.message}”</p>}
              </div>
              <div className="application-side">
                <StatusBadge status={app.status} />
                <span className="muted small">Applied {timeAgo(app.appliedAt)}</span>
              </div>
            </div>
          ))}
        </div>
      )}
    </div>
  );
}
