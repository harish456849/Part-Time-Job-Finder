import { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { api } from '../api';
import { timeAgo, categoryIcon, initials } from '../utils';
import { StatusBadge } from './MyApplications';
import ApplicantDetails from '../components/ApplicantDetails';

export default function PosterDashboard() {
  const [jobs, setJobs] = useState([]);
  const [applications, setApplications] = useState([]);
  const [expandedId, setExpandedId] = useState(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  useEffect(() => {
    let active = true;
    Promise.all([api.myJobs(), api.receivedApplications()])
      .then(([jobData, received]) => {
        if (!active) return;
        setJobs(jobData);
        setApplications(received);
      })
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
          <h1>My job posts</h1>
          <p className="muted">Manage your listings and review applicants.</p>
        </div>
        <Link to="/post" className="btn btn-primary btn-sm">
          + Post a job
        </Link>
      </div>

      {error && <div className="alert alert-error">{error}</div>}

      {loading ? (
        <p className="muted">Loading…</p>
      ) : (
        <>
          {jobs.length === 0 ? (
            <div className="empty">
              <div className="empty-emoji">🗂️</div>
              <h3>No jobs posted yet</h3>
              <p className="muted">Create your first listing to start receiving applications.</p>
              <Link to="/post" className="btn btn-primary">Post a job</Link>
            </div>
          ) : (
            <div className="stack">
              {jobs.map((job) => (
                <div key={job.id} className="application-row card">
                  <div className="application-main">
                    <h3>
                      <Link to={`/jobs/${job.id}`}>{job.title}</Link>
                    </h3>
                    <p className="muted small">
                      {categoryIcon(job.category)} {job.category} · 📍 {job.city} · Posted {timeAgo(job.postedAt)}
                    </p>
                  </div>
                  <div className="application-side row-actions">
                    <Link to={`/jobs/${job.id}/applicants`} className="btn btn-primary btn-sm">
                      View applicants
                    </Link>
                  </div>
                </div>
              ))}
            </div>
          )}

          <section className="poster-section">
            <div className="section-head">
              <div>
                <h2>Applicants</h2>
                <p className="muted small">
                  {applications.length} application{applications.length === 1 ? '' : 's'} across
                  your jobs. Open “View details” to see the applicant&apos;s skills, education,
                  experience and certificates.
                </p>
              </div>
            </div>

            {applications.length === 0 ? (
              <div className="empty poster-empty">
                <div className="empty-emoji">📬</div>
                <h3>No applicants yet</h3>
                <p className="muted">Share your listings to attract candidates.</p>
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
                          Applied to{' '}
                          <Link to={`/jobs/${app.jobId}`} className="inline-link">
                            {app.jobTitle}
                          </Link>{' '}
                          · {timeAgo(app.appliedAt)}
                        </p>
                        <p className="muted small">
                          ✉️ {app.email}
                          {app.phone ? ` · 📞 ${app.phone}` : ''}
                        </p>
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
                      <Link
                        to={`/jobs/${app.jobId}/applicants`}
                        className="btn btn-secondary btn-sm"
                      >
                        Manage status
                      </Link>
                      <a className="btn btn-secondary btn-sm" href={`mailto:${app.email}`}>
                        Email candidate
                      </a>
                    </div>
                  </div>
                ))}
              </div>
            )}
          </section>
        </>
      )}
    </div>
  );
}
