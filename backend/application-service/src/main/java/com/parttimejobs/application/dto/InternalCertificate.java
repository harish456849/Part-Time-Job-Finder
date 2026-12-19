package com.parttimejobs.application.dto;

/**
 * Mirrors com.parttimejobs.auth.dto.InternalCertificate. Used only for the
 * Feign call to /internal/users/{id}/profile.
 */
public record InternalCertificate(
        Long id,
        String title,
        String issuer,
        String issuedOn,
        String originalFilename,
        String contentType,
        long sizeBytes
) {
}
