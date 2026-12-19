package com.parttimejobs.auth.dto;

import com.parttimejobs.auth.model.Certificate;

/**
 * Certificate metadata sent to application-service when a student applies.
 * The file itself is fetched later through the internal file endpoint.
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
    public static InternalCertificate from(Certificate certificate) {
        return new InternalCertificate(
                certificate.getId(),
                certificate.getTitle(),
                certificate.getIssuer(),
                certificate.getIssuedOn(),
                certificate.getOriginalFilename(),
                certificate.getContentType(),
                certificate.getSizeBytes()
        );
    }
}
