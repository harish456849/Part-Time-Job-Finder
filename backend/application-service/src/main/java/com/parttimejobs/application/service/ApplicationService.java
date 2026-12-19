package com.parttimejobs.application.service;

import com.parttimejobs.application.client.AuthServiceClient;
import com.parttimejobs.application.client.JobServiceClient;
import com.parttimejobs.application.dto.ApplicationNotification;
import com.parttimejobs.application.dto.ApplicationRequest;
import com.parttimejobs.application.dto.ApplicationResponse;
import com.parttimejobs.application.dto.CertificateDownload;
import com.parttimejobs.application.dto.InternalApplicantProfile;
import com.parttimejobs.application.dto.InternalCertificate;
import com.parttimejobs.application.dto.InternalJobResponse;
import com.parttimejobs.common.exception.ConflictException;
import com.parttimejobs.common.exception.ResourceNotFoundException;
import com.parttimejobs.common.model.Role;
import com.parttimejobs.common.security.AuthUser;
import com.parttimejobs.application.model.Application;
import com.parttimejobs.application.model.ApplicationCertificate;
import com.parttimejobs.application.repository.ApplicationRepository;
import feign.FeignException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Set;

@Service
public class ApplicationService {

    private static final Logger log = LoggerFactory.getLogger(ApplicationService.class);

    private static final Set<String> ALLOWED_STATUSES =
            Set.of("PENDING", "SHORTLISTED", "ACCEPTED", "REJECTED");

    private final ApplicationRepository applicationRepository;
    private final JobServiceClient jobServiceClient;
    private final AuthServiceClient authServiceClient;
    private final ApplicationEventPublisher eventPublisher;

    public ApplicationService(ApplicationRepository applicationRepository,
                              JobServiceClient jobServiceClient,
                              AuthServiceClient authServiceClient,
                              ApplicationEventPublisher eventPublisher) {
        this.applicationRepository = applicationRepository;
        this.jobServiceClient = jobServiceClient;
        this.authServiceClient = authServiceClient;
        this.eventPublisher = eventPublisher;
    }

    @Transactional
    public ApplicationResponse apply(Long jobId, ApplicationRequest request, AuthUser applicant) {
        InternalJobResponse job = requireJob(jobId);
        if (!job.active()) {
            throw new ResourceNotFoundException("Job not found");
        }

        if (applicationRepository.existsByJobIdAndApplicantId(jobId, applicant.getId())) {
            throw new ConflictException("You have already applied for this job");
        }

        Application application = new Application();
        // Job snapshot from job-service (the owner of the jobs table).
        application.setJobId(job.id());
        application.setJobTitle(job.title());
        application.setJobCompany(job.company());
        application.setPosterId(job.posterId());
        application.setPosterName(job.posterName());
        application.setPosterEmail(job.posterEmail() != null ? job.posterEmail() : job.contactEmail());
        // Applicant snapshot from the verified JWT claims.
        application.setApplicantId(applicant.getId());
        application.setApplicantName(applicant.getName());
        application.setEmail(applicant.getEmail());
        application.setPhone(trimToNull(request.phone()));
        application.setMessage(trimToNull(request.message()));
        // Snapshot the student's profile details and certificate metadata so
        // the recruiter sees what was true at the moment of applying.
        snapshotProfile(application, applicant.getId());
        application.setStatus("PENDING");

        Application saved;
        try {
            // Flush now so the database unique constraint (job_id, applicant_id)
            // can reject two simultaneous duplicate requests. Checking
            // existsBy... alone is a time-of-check/time-of-use race.
            saved = applicationRepository.saveAndFlush(application);
        } catch (DataIntegrityViolationException ex) {
            throw new ConflictException("You have already applied for this job");
        }

        // Notify the poster after the transaction commits (see EmailService).
        eventPublisher.publishEvent(new ApplicationNotification(
                saved.getJobId(),
                saved.getJobTitle(),
                saved.getJobCompany(),
                saved.getPosterName(),
                saved.getPosterEmail(),
                saved.getApplicantName(),
                saved.getEmail(),
                saved.getPhone(),
                saved.getMessage(),
                saved.getAppliedAt()
        ));

        return ApplicationResponse.from(saved);
    }

    @Transactional(readOnly = true)
    public List<ApplicationResponse> applicationsFor(Long jobId, AuthUser viewer) {
        InternalJobResponse job = requireJob(jobId);
        requireOwnerOrAdmin(job.posterId(), viewer);
        return applicationRepository.findByJobIdOrderByAppliedAtDesc(jobId)
                .stream()
                .map(ApplicationResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<ApplicationResponse> myApplications(AuthUser applicant) {
        return applicationRepository.findByApplicantIdOrderByAppliedAtDesc(applicant.getId())
                .stream()
                .map(ApplicationResponse::from)
                .toList();
    }

    /** Every application received on the poster's jobs (admins see all). */
    @Transactional(readOnly = true)
    public List<ApplicationResponse> receivedApplications(AuthUser viewer) {
        List<Application> applications;
        if (viewer.getRole() == Role.ADMIN) {
            applications = applicationRepository.findAllByOrderByAppliedAtDesc();
        } else if (viewer.getRole() == Role.POSTER) {
            applications = applicationRepository.findByPosterIdOrderByAppliedAtDesc(viewer.getId());
        } else {
            throw new AccessDeniedException("Only employers and admins can view applicants");
        }
        return applications.stream().map(ApplicationResponse::from).toList();
    }

    /**
     * Fetches a certificate attached to an application. Allowed for the poster
     * who owns the job, admins, and the applicant who uploaded it.
     */
    @Transactional(readOnly = true)
    public CertificateDownload certificate(Long applicationId, Long certificateId, AuthUser viewer) {
        Application application = applicationRepository.findById(applicationId)
                .orElseThrow(() -> new ResourceNotFoundException("Application not found"));
        boolean applicant = application.getApplicantId() != null
                && application.getApplicantId().equals(viewer.getId());
        boolean recruiter = viewer.getRole() == Role.ADMIN
                || (viewer.getRole() == Role.POSTER
                && application.getPosterId() != null
                && application.getPosterId().equals(viewer.getId()));
        if (!applicant && !recruiter) {
            throw new AccessDeniedException("You do not have access to this certificate");
        }
        ApplicationCertificate certificate = application.getCertificates().stream()
                .filter(c -> certificateId.equals(c.getCertificateId()))
                .findFirst()
                .orElseThrow(() -> new ResourceNotFoundException("Certificate not found"));
        try {
            ResponseEntity<byte[]> response = authServiceClient.certificateFile(
                    application.getApplicantId(), certificateId);
            byte[] bytes = response.getBody();
            if (bytes == null) {
                throw new ResourceNotFoundException("Certificate file is no longer available");
            }
            return new CertificateDownload(bytes, certificate.getContentType(),
                    certificate.getOriginalFilename());
        } catch (FeignException.NotFound ex) {
            throw new ResourceNotFoundException("Certificate file is no longer available");
        }
    }

    @Transactional
    public ApplicationResponse updateStatus(Long applicationId, String status, AuthUser viewer) {
        Application application = applicationRepository.findById(applicationId)
                .orElseThrow(() -> new ResourceNotFoundException("Application not found"));
        requireOwnerOrAdmin(application.getPosterId(), viewer);

        String normalized = status == null ? "" : status.trim().toUpperCase();
        if (!ALLOWED_STATUSES.contains(normalized)) {
            throw new IllegalArgumentException("Status must be one of " + ALLOWED_STATUSES);
        }

        application.setStatus(normalized);
        return ApplicationResponse.from(applicationRepository.save(application));
    }

    @Transactional(readOnly = true)
    public long count() {
        return applicationRepository.count();
    }

    private void snapshotProfile(Application application, Long applicantId) {
        try {
            InternalApplicantProfile profile = authServiceClient.profile(applicantId);
            application.setApplicantCity(trimToNull(profile.city()));
            application.setApplicantEducation(trimToNull(profile.education()));
            application.setApplicantSkills(trimToNull(profile.skills()));
            application.setApplicantExperience(trimToNull(profile.experience()));
            application.setApplicantAvailability(trimToNull(profile.availability()));
            application.setApplicantAbout(trimToNull(profile.about()));
            if (application.getPhone() == null) {
                application.setPhone(trimToNull(profile.phone()));
            }
            if (profile.certificates() != null) {
                for (InternalCertificate certificate : profile.certificates()) {
                    if (certificate == null || certificate.id() == null
                            || certificate.originalFilename() == null
                            || certificate.contentType() == null) {
                        continue;
                    }
                    ApplicationCertificate snapshot = new ApplicationCertificate();
                    snapshot.setCertificateId(certificate.id());
                    snapshot.setTitle(certificate.title() == null ? "Certificate" : certificate.title());
                    snapshot.setIssuer(trimToNull(certificate.issuer()));
                    snapshot.setIssuedOn(trimToNull(certificate.issuedOn()));
                    snapshot.setOriginalFilename(certificate.originalFilename());
                    snapshot.setContentType(certificate.contentType());
                    snapshot.setSizeBytes(certificate.sizeBytes());
                    application.addCertificate(snapshot);
                }
            }
        } catch (Exception ex) {
            // Profile data is optional: never block an application because
            // auth-service is briefly unavailable.
            log.warn("Could not load profile snapshot for applicant {}: {}",
                    applicantId, ex.getMessage());
        }
    }

    private InternalJobResponse requireJob(Long jobId) {
        try {
            return jobServiceClient.job(jobId);
        } catch (FeignException.NotFound ex) {
            throw new ResourceNotFoundException("Job not found");
        }
    }

    private void requireOwnerOrAdmin(Long posterId, AuthUser viewer) {
        if (viewer.getRole() == Role.ADMIN) {
            return;
        }
        if (posterId == null || !posterId.equals(viewer.getId())) {
            throw new AccessDeniedException("You do not have access to this job's applications");
        }
    }

    private static String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
