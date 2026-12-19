package com.parttimejobs.auth.service;

import com.parttimejobs.auth.dto.CertificateFile;
import com.parttimejobs.auth.dto.CertificateResponse;
import com.parttimejobs.auth.dto.InternalApplicantProfile;
import com.parttimejobs.auth.dto.InternalCertificate;
import com.parttimejobs.auth.dto.ProfileRequest;
import com.parttimejobs.auth.dto.ProfileResponse;
import com.parttimejobs.auth.model.AppUser;
import com.parttimejobs.auth.model.Certificate;
import com.parttimejobs.auth.model.StudentProfile;
import com.parttimejobs.auth.repository.CertificateRepository;
import com.parttimejobs.auth.repository.StudentProfileRepository;
import com.parttimejobs.auth.repository.UserRepository;
import com.parttimejobs.common.exception.ResourceNotFoundException;
import com.parttimejobs.common.security.AuthUser;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.time.Instant;
import java.util.List;

@Service
public class ProfileService {

    private final StudentProfileRepository profileRepository;
    private final CertificateRepository certificateRepository;
    private final UserRepository userRepository;
    private final CertificateStorage storage;
    private final int maxCertificates;

    public ProfileService(StudentProfileRepository profileRepository,
                          CertificateRepository certificateRepository,
                          UserRepository userRepository,
                          CertificateStorage storage,
                          @Value("${app.uploads.max-certificates-per-user:10}") int maxCertificates) {
        this.profileRepository = profileRepository;
        this.certificateRepository = certificateRepository;
        this.userRepository = userRepository;
        this.storage = storage;
        this.maxCertificates = maxCertificates;
    }

    @Transactional(readOnly = true)
    public ProfileResponse getProfile(AuthUser user) {
        AppUser account = requireUser(user.getId());
        StudentProfile profile = profileRepository.findByUserId(user.getId()).orElse(null);
        List<Certificate> certificates =
                certificateRepository.findByUserIdOrderByUploadedAtDesc(user.getId());
        return buildResponse(account, profile, certificates);
    }

    @Transactional
    public ProfileResponse updateProfile(AuthUser user, ProfileRequest request) {
        AppUser account = requireUser(user.getId());
        StudentProfile profile = profileRepository.findByUserId(user.getId()).orElseGet(() -> {
            StudentProfile created = new StudentProfile();
            created.setUserId(user.getId());
            return created;
        });
        profile.setPhone(trimToNull(request.phone()));
        profile.setCity(trimToNull(request.city()));
        profile.setEducation(trimToNull(request.education()));
        profile.setSkills(trimToNull(request.skills()));
        profile.setExperience(trimToNull(request.experience()));
        profile.setAvailability(trimToNull(request.availability()));
        profile.setAbout(trimToNull(request.about()));
        profile.setUpdatedAt(Instant.now());
        profileRepository.save(profile);

        List<Certificate> certificates =
                certificateRepository.findByUserIdOrderByUploadedAtDesc(user.getId());
        return buildResponse(account, profile, certificates);
    }

    @Transactional
    public CertificateResponse addCertificate(AuthUser user, MultipartFile file,
                                              String title, String issuer, String issuedOn) {
        requireUser(user.getId());

        String cleanTitle = trimToNull(title);
        if (cleanTitle == null) {
            throw new IllegalArgumentException("Certificate title is required");
        }
        if (cleanTitle.length() > 120) {
            throw new IllegalArgumentException("Certificate title must be under 120 characters");
        }
        String cleanIssuer = trimToNull(issuer);
        if (cleanIssuer != null && cleanIssuer.length() > 120) {
            throw new IllegalArgumentException("Issuer must be under 120 characters");
        }
        String cleanIssuedOn = trimToNull(issuedOn);
        if (cleanIssuedOn != null && cleanIssuedOn.length() > 40) {
            throw new IllegalArgumentException("Date must be under 40 characters");
        }

        if (certificateRepository.countByUserId(user.getId()) >= maxCertificates) {
            throw new IllegalArgumentException(
                    "You can upload up to " + maxCertificates + " certificates. Remove one first.");
        }

        CertificateStorage.StoredCertificate stored = storage.store(file);

        Certificate certificate = new Certificate();
        certificate.setUserId(user.getId());
        certificate.setTitle(cleanTitle);
        certificate.setIssuer(cleanIssuer);
        certificate.setIssuedOn(cleanIssuedOn);
        certificate.setOriginalFilename(stored.originalFilename());
        certificate.setStoredFilename(stored.storedFilename());
        certificate.setContentType(stored.contentType());
        certificate.setSizeBytes(stored.sizeBytes());
        try {
            certificate = certificateRepository.saveAndFlush(certificate);
        } catch (RuntimeException ex) {
            storage.deleteQuietly(stored.storedFilename());
            throw ex;
        }
        return CertificateResponse.from(certificate);
    }

    @Transactional
    public void deleteCertificate(AuthUser user, Long certificateId) {
        Certificate certificate = certificateRepository
                .findByIdAndUserId(certificateId, user.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Certificate not found"));
        certificateRepository.delete(certificate);
        certificateRepository.flush();
        storage.deleteQuietly(certificate.getStoredFilename());
    }

    @Transactional(readOnly = true)
    public CertificateFile certificateFile(AuthUser user, Long certificateId) {
        Certificate certificate = certificateRepository
                .findByIdAndUserId(certificateId, user.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Certificate not found"));
        return toFile(certificate);
    }

    // ---------------------------------------------------------------------
    // Internal (service-to-service) API used by application-service
    // ---------------------------------------------------------------------

    @Transactional(readOnly = true)
    public InternalApplicantProfile internalProfile(Long userId) {
        AppUser account = requireUser(userId);
        StudentProfile profile = profileRepository.findByUserId(userId).orElse(null);
        List<InternalCertificate> certificates = certificateRepository
                .findByUserIdOrderByUploadedAtDesc(userId)
                .stream()
                .map(InternalCertificate::from)
                .toList();
        return new InternalApplicantProfile(
                account.getId(),
                account.getName(),
                account.getEmail(),
                profile == null ? null : profile.getPhone(),
                profile == null ? null : profile.getCity(),
                profile == null ? null : profile.getEducation(),
                profile == null ? null : profile.getSkills(),
                profile == null ? null : profile.getExperience(),
                profile == null ? null : profile.getAvailability(),
                profile == null ? null : profile.getAbout(),
                certificates
        );
    }

    @Transactional(readOnly = true)
    public CertificateFile internalCertificateFile(Long userId, Long certificateId) {
        Certificate certificate = certificateRepository
                .findByIdAndUserId(certificateId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Certificate not found"));
        return toFile(certificate);
    }

    private CertificateFile toFile(Certificate certificate) {
        return new CertificateFile(
                storage.load(certificate.getStoredFilename()),
                certificate.getOriginalFilename(),
                certificate.getContentType(),
                certificate.getSizeBytes()
        );
    }

    private AppUser requireUser(Long userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
    }

    private ProfileResponse buildResponse(AppUser account, StudentProfile profile,
                                          List<Certificate> certificates) {
        return new ProfileResponse(
                account.getId(),
                account.getName(),
                account.getEmail(),
                profile == null ? null : profile.getPhone(),
                profile == null ? null : profile.getCity(),
                profile == null ? null : profile.getEducation(),
                profile == null ? null : profile.getSkills(),
                profile == null ? null : profile.getExperience(),
                profile == null ? null : profile.getAvailability(),
                profile == null ? null : profile.getAbout(),
                profile == null ? null : profile.getUpdatedAt(),
                certificates.stream().map(CertificateResponse::from).toList()
        );
    }

    private static String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
