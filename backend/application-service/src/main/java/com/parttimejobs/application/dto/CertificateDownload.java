package com.parttimejobs.application.dto;

/**
 * Bytes of a certificate fetched from auth-service, ready to stream to the
 * browser with a download filename.
 */
public record CertificateDownload(
        byte[] bytes,
        String contentType,
        String filename
) {
}
