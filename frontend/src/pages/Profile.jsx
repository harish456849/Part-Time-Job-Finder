import { useEffect, useRef, useState } from 'react';
import { api } from '../api';
import { initials, formatBytes, saveBlob } from '../utils';

const EMPTY_PROFILE = {
  phone: '',
  city: '',
  education: '',
  skills: '',
  experience: '',
  availability: '',
  about: '',
};

const PROFILE_FIELDS = Object.keys(EMPTY_PROFILE);
const EMPTY_CERT = { title: '', issuer: '', issuedOn: '' };

function pickProfile(data) {
  const profile = {};
  for (const field of PROFILE_FIELDS) profile[field] = data?.[field] || '';
  return profile;
}

export default function Profile() {
  const [account, setAccount] = useState({ name: '', email: '' });
  const [profile, setProfile] = useState(EMPTY_PROFILE);
  const [certificates, setCertificates] = useState([]);
  const [loading, setLoading] = useState(true);
  const [loadError, setLoadError] = useState('');

  const [saving, setSaving] = useState(false);
  const [saved, setSaved] = useState(false);
  const [error, setError] = useState('');
  const [fieldErrors, setFieldErrors] = useState({});

  const [certForm, setCertForm] = useState(EMPTY_CERT);
  const [file, setFile] = useState(null);
  const fileInputRef = useRef(null);
  const [uploading, setUploading] = useState(false);
  const [uploadError, setUploadError] = useState('');
  const [certError, setCertError] = useState('');
  const [busyCertId, setBusyCertId] = useState(null);

  useEffect(() => {
    let active = true;
    api
      .profile()
      .then((data) => {
        if (!active) return;
        setAccount({ name: data.name || '', email: data.email || '' });
        setProfile(pickProfile(data));
        setCertificates(data.certificates || []);
      })
      .catch((err) => active && setLoadError(err.message))
      .finally(() => active && setLoading(false));
    return () => {
      active = false;
    };
  }, []);

  function updateProfileField(e) {
    setSaved(false);
    setProfile((prev) => ({ ...prev, [e.target.name]: e.target.value }));
  }

  function updateCertField(e) {
    setCertForm((prev) => ({ ...prev, [e.target.name]: e.target.value }));
  }

  async function saveProfile(e) {
    e.preventDefault();
    setSaving(true);
    setError('');
    setSaved(false);
    setFieldErrors({});
    try {
      const data = await api.updateProfile(profile);
      setProfile(pickProfile(data));
      setCertificates(data.certificates || []);
      setSaved(true);
    } catch (err) {
      setError(err.message);
      setFieldErrors(err.fieldErrors || {});
    } finally {
      setSaving(false);
    }
  }

  async function uploadCertificate(e) {
    e.preventDefault();
    setUploadError('');
    if (!file) {
      setUploadError('Choose a certificate file to upload');
      return;
    }
    setUploading(true);
    try {
      const formData = new FormData();
      formData.append('title', certForm.title.trim());
      if (certForm.issuer.trim()) formData.append('issuer', certForm.issuer.trim());
      if (certForm.issuedOn.trim()) formData.append('issuedOn', certForm.issuedOn.trim());
      formData.append('file', file);

      const certificate = await api.uploadCertificate(formData);
      setCertificates((prev) => [certificate, ...prev]);
      setCertForm(EMPTY_CERT);
      setFile(null);
      if (fileInputRef.current) fileInputRef.current.value = '';
    } catch (err) {
      setUploadError(err.fieldErrors?.file || err.fieldErrors?.title || err.message);
    } finally {
      setUploading(false);
    }
  }

  async function downloadCertificate(certificate) {
    setBusyCertId(certificate.id);
    setCertError('');
    try {
      const { blob, filename } = await api.downloadProfileCertificate(certificate.id);
      saveBlob(blob, filename || certificate.originalFilename || 'certificate');
    } catch (err) {
      setCertError(err.message);
    } finally {
      setBusyCertId(null);
    }
  }

  async function removeCertificate(certificate) {
    if (!window.confirm(`Remove “${certificate.title}”? Employers will no longer see it.`)) {
      return;
    }
    setBusyCertId(certificate.id);
    setCertError('');
    try {
      await api.deleteCertificate(certificate.id);
      setCertificates((prev) => prev.filter((c) => c.id !== certificate.id));
    } catch (err) {
      setCertError(err.message);
    } finally {
      setBusyCertId(null);
    }
  }

  function err(name) {
    return fieldErrors[name] ? (
      <small className="field-error">{fieldErrors[name]}</small>
    ) : null;
  }

  return (
    <div className="container dash profile-page">
      <div className="dash-head">
        <div>
          <h1>My profile</h1>
          <p className="muted">
            Tell employers what you know and what you&apos;ve done. Your details and certificates
            are shared with the employer when you apply for a job.
          </p>
        </div>
      </div>

      {loadError && <div className="alert alert-error">{loadError}</div>}

      {loading ? (
        <p className="muted">Loading…</p>
      ) : (
        <>
          <div className="card">
            <div className="profile-card-head">
              <div className="avatar avatar-lg">{initials(account.name)}</div>
              <div>
                <h2>{account.name}</h2>
                <p className="muted small">{account.email}</p>
              </div>
            </div>

            {error && <div className="alert alert-error">{error}</div>}
            {saved && (
              <div className="alert alert-success">
                Profile saved. It will be shared with employers when you apply.
              </div>
            )}

            <form className="form" onSubmit={saveProfile}>
              <div className="form-row">
                <label className="field">
                  <span>Phone</span>
                  <input
                    name="phone"
                    value={profile.phone}
                    onChange={updateProfileField}
                    maxLength={30}
                    placeholder="+91 …"
                  />
                  {err('phone')}
                </label>

                <label className="field">
                  <span>City</span>
                  <input
                    name="city"
                    value={profile.city}
                    onChange={updateProfileField}
                    maxLength={80}
                    placeholder="e.g. Bengaluru"
                  />
                  {err('city')}
                </label>
              </div>

              <label className="field">
                <span>Education / qualification</span>
                <input
                  name="education"
                  value={profile.education}
                  onChange={updateProfileField}
                  maxLength={200}
                  placeholder="e.g. B.Sc Computer Science, Delhi University (2025)"
                />
                {err('education')}
              </label>

              <label className="field">
                <span>Skills / knowledge</span>
                <textarea
                  name="skills"
                  rows="2"
                  value={profile.skills}
                  onChange={updateProfileField}
                  maxLength={1000}
                  placeholder="Separate with commas — e.g. Python, React, Spoken English, Driving licence"
                />
                {err('skills')}
              </label>

              <div className="form-row">
                <label className="field">
                  <span>Availability</span>
                  <input
                    name="availability"
                    value={profile.availability}
                    onChange={updateProfileField}
                    maxLength={120}
                    placeholder="e.g. Weekends and evenings, 15 hrs/week"
                  />
                  {err('availability')}
                </label>

                <label className="field">
                  <span>Experience</span>
                  <input
                    name="experience"
                    value={profile.experience}
                    onChange={updateProfileField}
                    maxLength={1000}
                    placeholder="e.g. 6 months tutoring; 1 year café weekends"
                  />
                  {err('experience')}
                </label>
              </div>

              <label className="field">
                <span>About you</span>
                <textarea
                  name="about"
                  rows="3"
                  value={profile.about}
                  onChange={updateProfileField}
                  maxLength={1500}
                  placeholder="A short introduction — what kind of work you're looking for and why you're a good fit."
                />
                {err('about')}
              </label>

              <div className="profile-actions">
                <button type="submit" className="btn btn-primary" disabled={saving}>
                  {saving ? 'Saving…' : 'Save profile'}
                </button>
              </div>
            </form>
          </div>

          <div className="card profile-section">
            <h2>Certificates</h2>
            <p className="muted small">
              Upload proof of your skills — course certificates, marksheets, first-aid or driving
              licence. PDF, PNG, JPG, WEBP, DOC or DOCX, up to 5 MB each.
            </p>

            {certError && <div className="alert alert-error">{certError}</div>}

            {certificates.length === 0 ? (
              <p className="muted small cert-empty">
                No certificates uploaded yet. Adding at least one helps employers trust your
                profile.
              </p>
            ) : (
              <ul className="cert-list">
                {certificates.map((certificate) => (
                  <li key={certificate.id} className="cert-item">
                    <div className="cert-info">
                      <strong>{certificate.title}</strong>
                      <span className="muted small">
                        {[
                          certificate.issuer,
                          certificate.issuedOn,
                          certificate.originalFilename,
                        ]
                          .filter(Boolean)
                          .join(' · ')}
                        {certificate.sizeBytes
                          ? ` (${formatBytes(certificate.sizeBytes)})`
                          : ''}
                      </span>
                    </div>
                    <div className="cert-actions">
                      <button
                        type="button"
                        className="btn btn-secondary btn-sm"
                        disabled={busyCertId === certificate.id}
                        onClick={() => downloadCertificate(certificate)}
                      >
                        Download
                      </button>
                      <button
                        type="button"
                        className="btn btn-secondary btn-sm"
                        disabled={busyCertId === certificate.id}
                        onClick={() => removeCertificate(certificate)}
                      >
                        Remove
                      </button>
                    </div>
                  </li>
                ))}
              </ul>
            )}

            <form className="form certificate-form" onSubmit={uploadCertificate}>
              <h3>Add a certificate</h3>

              <div className="form-row">
                <label className="field">
                  <span>Title *</span>
                  <input
                    name="title"
                    value={certForm.title}
                    onChange={updateCertField}
                    maxLength={120}
                    required
                    placeholder="e.g. Python Programming Certificate"
                  />
                </label>

                <label className="field">
                  <span>Issued by</span>
                  <input
                    name="issuer"
                    value={certForm.issuer}
                    onChange={updateCertField}
                    maxLength={120}
                    placeholder="e.g. Coursera / NPTEL / College"
                  />
                </label>
              </div>

              <div className="form-row">
                <label className="field">
                  <span>Year / date</span>
                  <input
                    name="issuedOn"
                    value={certForm.issuedOn}
                    onChange={updateCertField}
                    maxLength={40}
                    placeholder="e.g. 2025"
                  />
                </label>

                <label className="field">
                  <span>File *</span>
                  <input
                    ref={fileInputRef}
                    type="file"
                    accept=".pdf,.png,.jpg,.jpeg,.webp,.doc,.docx"
                    onChange={(e) => setFile(e.target.files?.[0] || null)}
                  />
                </label>
              </div>

              {uploadError && <div className="alert alert-error">{uploadError}</div>}

              <div className="profile-actions">
                <button type="submit" className="btn btn-primary" disabled={uploading}>
                  {uploading ? 'Uploading…' : 'Upload certificate'}
                </button>
              </div>
            </form>
          </div>
        </>
      )}
    </div>
  );
}
