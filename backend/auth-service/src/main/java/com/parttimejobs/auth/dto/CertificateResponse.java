package com.parttimejobs.auth.dto;

import com.parttimejobs.auth.model.Certificate;

import java.time.Instant;

public record CertificateResponse(
        Long id,
        String title,
        String issuer,
        String issuedOn,
        String originalFilename,
        String contentType,
        long sizeBytes,
        Instant uploadedAt
) {
    public static CertificateResponse from(Certificate certificate) {
        return new CertificateResponse(
                certificate.getId(),
                certificate.getTitle(),
                certificate.getIssuer(),
                certificate.getIssuedOn(),
                certificate.getOriginalFilename(),
                certificate.getContentType(),
                certificate.getSizeBytes(),
                certificate.getUploadedAt()
        );
    }
}
