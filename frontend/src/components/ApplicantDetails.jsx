import { useState } from 'react';
import { api } from '../api';
import { formatBytes, saveBlob } from '../utils';

function DetailBlock({ label, children }) {
  if (!children) return null;
  return (
    <div className="detail-block">
      <span className="detail-label">{label}</span>
      <p className="pre-line">{children}</p>
    </div>
  );
}

/**
 * Profile snapshot + certificate downloads for one application.
 * Shared by the recruiter dashboard and the per-job applicants page.
 */
export default function ApplicantDetails({ application }) {
  const [downloadingId, setDownloadingId] = useState(null);
  const [error, setError] = useState('');

  const certificates = application.certificates || [];
  const skills = (application.skills || '')
    .split(',')
    .map((skill) => skill.trim())
    .filter(Boolean);
  const hasProfile = Boolean(
    application.city ||
      application.education ||
      skills.length ||
      application.experience ||
      application.availability ||
      application.about ||
      certificates.length
  );

  async function download(cert) {
    setDownloadingId(cert.certificateId);
    setError('');
    try {
      const { blob, filename } = await api.downloadApplicationCertificate(
        application.id,
        cert.certificateId
      );
      saveBlob(blob, filename || cert.originalFilename || 'certificate');
    } catch (err) {
      setError(err.message);
    } finally {
      setDownloadingId(null);
    }
  }

  if (!hasProfile) {
    return (
      <div className="applicant-details">
        <p className="muted small">
          This applicant has not added profile details or certificates yet.
        </p>
      </div>
    );
  }

  return (
    <div className="applicant-details">
      {error && <div className="alert alert-error">{error}</div>}

      <div className="detail-grid-sm">
        <DetailBlock label="City">{application.city}</DetailBlock>
        <DetailBlock label="Education">{application.education}</DetailBlock>
        <DetailBlock label="Availability">{application.availability}</DetailBlock>
      </div>

      {skills.length > 0 && (
        <div className="detail-block">
          <span className="detail-label">Skills / knowledge</span>
          <div className="tags detail-tags">
            {skills.map((skill) => (
              <span key={skill} className="tag">
                {skill}
              </span>
            ))}
          </div>
        </div>
      )}

      <DetailBlock label="Experience">{application.experience}</DetailBlock>
      <DetailBlock label="About">{application.about}</DetailBlock>

      <div className="detail-block">
        <span className="detail-label">
          Certificates{certificates.length > 0 ? ` (${certificates.length})` : ''}
        </span>
        {certificates.length === 0 ? (
          <p className="muted small">No certificates attached.</p>
        ) : (
          <ul className="cert-list">
            {certificates.map((cert) => (
              <li key={cert.certificateId} className="cert-item">
                <div className="cert-info">
                  <strong>{cert.title}</strong>
                  <span className="muted small">
                    {[cert.issuer, cert.issuedOn, cert.originalFilename]
                      .filter(Boolean)
                      .join(' · ')}
                    {cert.sizeBytes ? ` (${formatBytes(cert.sizeBytes)})` : ''}
                  </span>
                </div>
                <button
                  type="button"
                  className="btn btn-secondary btn-sm"
                  disabled={downloadingId === cert.certificateId}
                  onClick={() => download(cert)}
                >
                  {downloadingId === cert.certificateId ? 'Downloading…' : 'Download'}
                </button>
              </li>
            ))}
          </ul>
        )}
      </div>
    </div>
  );
}
