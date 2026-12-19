import { Link } from 'react-router-dom';
import { formatPay, formatShift, timeAgo, initials, categoryIcon } from '../utils';

export default function JobCard({ job }) {
  return (
    <Link to={`/jobs/${job.id}`} className="job-card">
      <div className="job-card-top">
        <div className="avatar">{initials(job.company)}</div>
        <div className="job-card-head">
          <h3>{job.title}</h3>
          <p className="muted">{job.company}</p>
        </div>
        <span className="pay">{formatPay(job)}</span>
      </div>

      <div className="tags">
        <span className="tag">
          {categoryIcon(job.category)} {job.category}
        </span>
        <span className="tag">📍 {job.city}</span>
        <span className="tag">🕒 {formatShift(job.shift)}</span>
      </div>

      <div className="job-card-foot">
        <span className="muted small">
          {job.hoursPerWeek ? `${job.hoursPerWeek} hrs/week` : 'Flexible hours'}
        </span>
        <span className="muted small">{timeAgo(job.postedAt)}</span>
      </div>
    </Link>
  );
}
