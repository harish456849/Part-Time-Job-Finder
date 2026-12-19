package com.parttimejobs.auth.dto;

import java.time.Instant;
import java.util.List;

public record ProfileResponse(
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
        Instant updatedAt,
        List<CertificateResponse> certificates
) {
}
