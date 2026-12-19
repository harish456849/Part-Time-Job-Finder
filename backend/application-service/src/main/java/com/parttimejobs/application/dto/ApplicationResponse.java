package com.parttimejobs.application.dto;

import com.parttimejobs.application.model.Application;

import java.time.Instant;
import java.util.List;

public record ApplicationResponse(
        Long id,
        Long jobId,
        String jobTitle,
        String jobCompany,
        String applicantName,
        String email,
        String phone,
        String message,
        String city,
        String education,
        String skills,
        String experience,
        String availability,
        String about,
        List<ApplicationCertificateResponse> certificates,
        String status,
        Instant appliedAt,
        Long applicantUserId
) {
    public static ApplicationResponse from(Application application) {
        return new ApplicationResponse(
                application.getId(),
                application.getJobId(),
                application.getJobTitle(),
                application.getJobCompany(),
                application.getApplicantName(),
                application.getEmail(),
                application.getPhone(),
                application.getMessage(),
                application.getApplicantCity(),
                application.getApplicantEducation(),
                application.getApplicantSkills(),
                application.getApplicantExperience(),
                application.getApplicantAvailability(),
                application.getApplicantAbout(),
                application.getCertificates().stream()
                        .map(ApplicationCertificateResponse::from)
                        .toList(),
                application.getStatus(),
                application.getAppliedAt(),
                application.getApplicantId()
        );
    }
}
