package com.parttimejobs.application.dto;

import java.util.List;

/**
 * Mirrors com.parttimejobs.auth.dto.InternalApplicantProfile. Used only for
 * the Feign call to /internal/users/{id}/profile.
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
