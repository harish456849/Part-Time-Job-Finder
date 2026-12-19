package com.parttimejobs.auth.service;

import com.parttimejobs.common.exception.ResourceNotFoundException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

/**
 * Stores certificate uploads on local disk under app.uploads.dir. Files are
 * renamed to random UUIDs and the content type is derived from the extension
 * whitelist (never from the client's Content-Type header).
 */
@Component
public class CertificateStorage {

    private static final Logger log = LoggerFactory.getLogger(CertificateStorage.class);

    private static final Map<String, String> CONTENT_TYPES = Map.of(
            "pdf", "application/pdf",
            "png", "image/png",
            "jpg", "image/jpeg",
            "jpeg", "image/jpeg",
            "webp", "image/webp",
            "doc", "application/msword",
            "docx", "application/vnd.openxmlformats-officedocument.wordprocessingml.document"
    );

    private final Path directory;
    private final long maxBytes;

    public CertificateStorage(@Value("${app.uploads.dir:uploads}") String uploadDir,
                              @Value("${app.uploads.max-certificate-bytes:5242880}") long maxBytes) {
        this.directory = Paths.get(uploadDir).toAbsolutePath().normalize().resolve("certificates");
        this.maxBytes = maxBytes;
    }

    public StoredCertificate store(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("Choose a certificate file to upload");
        }
        if (file.getSize() > maxBytes) {
            throw new IllegalArgumentException(
                    "Certificate file must be " + describeLimit(maxBytes) + " or smaller");
        }

        String original = sanitizeFilename(file.getOriginalFilename());
        String extension = extensionOf(original);
        String contentType = CONTENT_TYPES.get(extension);
        if (contentType == null) {
            throw new IllegalArgumentException(
                    "Only PDF, PNG, JPG, WEBP, DOC or DOCX files are allowed");
        }

        String storedFilename = UUID.randomUUID() + "." + extension;
        try {
            Files.createDirectories(directory);
            Path target = directory.resolve(storedFilename).normalize();
            if (!directory.equals(target.getParent())) {
                throw new IllegalArgumentException("Invalid filename");
            }
            try (InputStream in = file.getInputStream()) {
                Files.copy(in, target, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException ex) {
            throw new IllegalStateException("Could not save the uploaded certificate", ex);
        }

        return new StoredCertificate(original, storedFilename, contentType, file.getSize());
    }

    public Resource load(String storedFilename) {
        Path path = directory.resolve(storedFilename).normalize();
        if (!path.startsWith(directory) || !Files.isRegularFile(path)) {
            throw new ResourceNotFoundException("Certificate file not found");
        }
        return new FileSystemResource(path);
    }

    public void deleteQuietly(String storedFilename) {
        if (storedFilename == null) {
            return;
        }
        try {
            Path path = directory.resolve(storedFilename).normalize();
            if (path.startsWith(directory)) {
                Files.deleteIfExists(path);
            }
        } catch (IOException ex) {
            log.warn("Could not delete certificate file {}: {}", storedFilename, ex.getMessage());
        }
    }

    private static String sanitizeFilename(String original) {
        String name = original == null ? "" : original;
        name = name.replace('\\', '/');
        int slash = name.lastIndexOf('/');
        if (slash >= 0) {
            name = name.substring(slash + 1);
        }
        name = name.replaceAll("\\p{Cntrl}", "").trim();
        if (name.length() > 200) {
            String extension = extensionOf(name);
            int keep = extension.isEmpty() ? 200 : 200 - extension.length() - 1;
            name = name.substring(0, Math.max(0, keep))
                    + (extension.isEmpty() ? "" : "." + extension);
        }
        return name.isEmpty() ? "certificate" : name;
    }

    private static String extensionOf(String filename) {
        int dot = filename.lastIndexOf('.');
        if (dot < 0 || dot == filename.length() - 1) {
            return "";
        }
        return filename.substring(dot + 1).toLowerCase(Locale.ROOT);
    }

    private static String describeLimit(long bytes) {
        if (bytes >= 1024L * 1024L) {
            double mb = bytes / (1024.0 * 1024.0);
            String value = mb == Math.rint(mb) ? String.valueOf((long) mb)
                    : String.format(Locale.ROOT, "%.1f", mb);
            return value + " MB";
        }
        return (bytes / 1024) + " KB";
    }

    public record StoredCertificate(
            String originalFilename,
            String storedFilename,
            String contentType,
            long sizeBytes
    ) {
    }
}
