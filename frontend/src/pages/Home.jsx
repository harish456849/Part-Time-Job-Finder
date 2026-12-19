import { useEffect, useState } from 'react';
import { api } from '../api';
import JobCard from '../components/JobCard';
import { categoryIcon } from '../utils';

export default function Home() {
  const [q, setQ] = useState('');
  const [city, setCity] = useState('');
  const [category, setCategory] = useState('');
  const [jobs, setJobs] = useState([]);
  const [meta, setMeta] = useState({ categories: [], cities: [] });
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  useEffect(() => {
    api.meta().then(setMeta).catch(() => {});
  }, []);

  useEffect(() => {
    let active = true;
    setLoading(true);
    setError('');

    const timer = setTimeout(() => {
      api
        .jobs({ q, city, category })
        .then((data) => active && setJobs(data))
        .catch((err) => active && setError(err.message))
        .finally(() => active && setLoading(false));
    }, 250);

    return () => {
      active = false;
      clearTimeout(timer);
    };
  }, [q, city, category]);

  function onSubmit(e) {
    e.preventDefault();
  }

  const categories = ['', ...(meta.categories || [])];

  return (
    <div>
      <section className="hero">
        <div className="container hero-inner">
          <span className="eyebrow">Flexible work, close to home</span>
          <h1>
            Find part-time jobs that
            <br />
            fit your schedule
          </h1>
          <p className="hero-sub">
            Delivery, tutoring, cafes, events and more — discover gigs near you and apply in
            minutes.
          </p>

          <form className="search-bar" onSubmit={onSubmit}>
            <div className="search-field">
              <span className="search-icon">🔍</span>
              <input
                type="text"
                placeholder="Search job, company or skill"
                value={q}
                onChange={(e) => setQ(e.target.value)}
                aria-label="Search jobs"
              />
            </div>
            <div className="search-divider" />
            <div className="search-field">
              <span className="search-icon">📍</span>
              <input
                type="text"
                placeholder="City"
                value={city}
                onChange={(e) => setCity(e.target.value)}
                aria-label="Filter by city"
                list="city-options"
              />
              <datalist id="city-options">
                {(meta.cities || []).map((c) => (
                  <option key={c} value={c} />
                ))}
              </datalist>
            </div>
            <button type="submit" className="btn btn-primary search-btn">
              Search
            </button>
          </form>
        </div>
      </section>

      <div className="container">
        <div className="chips" role="tablist" aria-label="Job categories">
          {categories.map((c) => (
            <button
              key={c || 'all'}
              type="button"
              className={`chip ${category === c ? 'chip-active' : ''}`}
              onClick={() => setCategory(c)}
            >
              {c ? `${categoryIcon(c)} ${c}` : '✨ All jobs'}
            </button>
          ))}
        </div>

        <div className="results-head">
          <h2>{loading ? 'Finding jobs…' : `${jobs.length} job${jobs.length === 1 ? '' : 's'} available`}</h2>
          {(q || city || category) && (
            <button
              type="button"
              className="link-btn"
              onClick={() => {
                setQ('');
                setCity('');
                setCategory('');
              }}
            >
              Clear filters
            </button>
          )}
        </div>

        {error && <div className="alert alert-error">{error}</div>}

        {loading ? (
          <div className="job-grid">
            {Array.from({ length: 6 }).map((_, i) => (
              <div key={i} className="job-card skeleton-card">
                <div className="skeleton skeleton-line w60" />
                <div className="skeleton skeleton-line w40" />
                <div className="skeleton skeleton-line w80" />
              </div>
            ))}
          </div>
        ) : jobs.length === 0 ? (
          <div className="empty">
            <div className="empty-emoji">🔎</div>
            <h3>No jobs match your search</h3>
            <p className="muted">Try a different city or category, or clear the filters.</p>
          </div>
        ) : (
          <div className="job-grid">
            {jobs.map((job) => (
              <JobCard key={job.id} job={job} />
            ))}
          </div>
        )}
      </div>
    </div>
  );
}
