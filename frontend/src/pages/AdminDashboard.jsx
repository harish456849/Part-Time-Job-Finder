import { useEffect, useState } from 'react';
import { api } from '../api';
import { timeAgo } from '../utils';

export default function AdminDashboard() {
  const [stats, setStats] = useState(null);
  const [users, setUsers] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [busyId, setBusyId] = useState(null);

  useEffect(() => {
    let active = true;
    Promise.all([api.adminStats(), api.adminUsers()])
      .then(([s, u]) => {
        if (!active) return;
        setStats(s);
        setUsers(u);
      })
      .catch((err) => active && setError(err.message))
      .finally(() => active && setLoading(false));
    return () => {
      active = false;
    };
  }, []);

  async function toggle(user) {
    setBusyId(user.id);
    setError('');
    try {
      const updated = await api.adminSetEnabled(user.id, !user.enabled);
      setUsers((prev) => prev.map((u) => (u.id === updated.id ? updated : u)));
    } catch (err) {
      setError(err.message);
    } finally {
      setBusyId(null);
    }
  }

  return (
    <div className="container dash">
      <div className="dash-head">
        <div>
          <h1>Admin dashboard</h1>
          <p className="muted">Platform overview and user management.</p>
        </div>
      </div>

      {error && <div className="alert alert-error">{error}</div>}

      {loading ? (
        <p className="muted">Loading…</p>
      ) : (
        <>
          <div className="stat-grid">
            <div className="stat-card">
              <span className="stat-label">Users</span>
              <strong>{stats?.users ?? 0}</strong>
            </div>
            <div className="stat-card">
              <span className="stat-label">Jobs</span>
              <strong>{stats?.jobs ?? 0}</strong>
            </div>
            <div className="stat-card">
              <span className="stat-label">Applications</span>
              <strong>{stats?.applications ?? 0}</strong>
            </div>
          </div>

          <div className="card table-card">
            <h2>All users</h2>
            <div className="table-scroll">
              <table className="table">
                <thead>
                  <tr>
                    <th>Name</th>
                    <th>Email</th>
                    <th>Role</th>
                    <th>Joined</th>
                    <th>Status</th>
                    <th />
                  </tr>
                </thead>
                <tbody>
                  {users.map((u) => (
                    <tr key={u.id}>
                      <td>{u.name}</td>
                      <td className="muted">{u.email}</td>
                      <td><span className={`role-pill role-${u.role.toLowerCase()}`}>{u.role}</span></td>
                      <td className="muted small">{timeAgo(u.createdAt)}</td>
                      <td>
                        <span className={`status-badge ${u.enabled ? 'status-good' : 'status-bad'}`}>
                          {u.enabled ? 'ACTIVE' : 'DISABLED'}
                        </span>
                      </td>
                      <td>
                        <button
                          className="btn btn-secondary btn-sm"
                          disabled={busyId === u.id}
                          onClick={() => toggle(u)}
                        >
                          {u.enabled ? 'Disable' : 'Enable'}
                        </button>
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          </div>
        </>
      )}
    </div>
  );
}
