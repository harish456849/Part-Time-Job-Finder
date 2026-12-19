package com.parttimejobs.application.dto;

import com.parttimejobs.application.model.ApplicationCertificate;

public record ApplicationCertificateResponse(
        Long certificateId,
        String title,
        String issuer,
        String issuedOn,
        String originalFilename,
        String contentType,
        long sizeBytes
) {
    public static ApplicationCertificateResponse from(ApplicationCertificate certificate) {
        return new ApplicationCertificateResponse(
                certificate.getCertificateId(),
                certificate.getTitle(),
                certificate.getIssuer(),
                certificate.getIssuedOn(),
                certificate.getOriginalFilename(),
                certificate.getContentType(),
                certificate.getSizeBytes()
        );
    }
}
