package com.parttimejobs.auth.dto;

import java.util.List;

/**
 * Service-to-service contract consumed by application-service to snapshot the
 * applicant's profile when they apply. Not exposed by the gateway.
 */
public record InternalApplicantProfile(
        Long userId,
        String name,
        String email,
        String phone,
        String city,
        String education,
        String skills,
        String experience,
        String availability,
        String about,
        List<InternalCertificate> certificates
) {
}
