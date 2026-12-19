package com.parttimejobs.application.controller;

import com.parttimejobs.application.dto.ApplicationRequest;
import com.parttimejobs.application.dto.ApplicationResponse;
import com.parttimejobs.application.dto.CertificateDownload;
import com.parttimejobs.application.dto.UpdateStatusRequest;
import com.parttimejobs.application.service.ApplicationService;
import com.parttimejobs.common.security.AuthUser;
import jakarta.validation.Valid;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.nio.charset.StandardCharsets;
import java.util.List;

/**
 * These paths are routed here by the gateway, keeping the public API the React
 * app already uses.
 */
@RestController
@RequestMapping("/api")
public class ApplicationController {

    private final ApplicationService applicationService;

    public ApplicationController(ApplicationService applicationService) {
        this.applicationService = applicationService;
    }

    @PostMapping("/jobs/{jobId}/apply")
    @ResponseStatus(HttpStatus.CREATED)
    public ApplicationResponse apply(@PathVariable Long jobId,
                                     @Valid @RequestBody ApplicationRequest request,
                                     @AuthenticationPrincipal AuthUser user) {
        return applicationService.apply(jobId, request, user);
    }

    @GetMapping("/jobs/{jobId}/applications")
    public List<ApplicationResponse> applications(@PathVariable Long jobId,
                                                  @AuthenticationPrincipal AuthUser user) {
        return applicationService.applicationsFor(jobId, user);
    }

    /** Applications submitted by the logged-in job seeker. */
    @GetMapping("/applications/me")
    public List<ApplicationResponse> mine(@AuthenticationPrincipal AuthUser user) {
        return applicationService.myApplications(user);
    }

    /** All applications across the poster's jobs, newest first (recruiter dashboard). */
    @GetMapping("/applications/received")
    public List<ApplicationResponse> received(@AuthenticationPrincipal AuthUser user) {
        return applicationService.receivedApplications(user);
    }

    /** Download a certificate attached to an application (poster, admin, or applicant). */
    @GetMapping("/applications/{id}/certificates/{certificateId}")
    public ResponseEntity<byte[]> certificate(@PathVariable Long id,
                                              @PathVariable Long certificateId,
                                              @AuthenticationPrincipal AuthUser user) {
        CertificateDownload file = applicationService.certificate(id, certificateId, user);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(file.contentType()))
                .contentLength(file.bytes().length)
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.attachment()
                                .filename(file.filename(), StandardCharsets.UTF_8)
                                .build()
                                .toString())
                .body(file.bytes());
    }

    /** Job poster (or admin) moves an application through PENDING -> SHORTLISTED -> ACCEPTED/REJECTED. */
    @PatchMapping("/applications/{id}/status")
    public ApplicationResponse updateStatus(@PathVariable Long id,
                                            @Valid @RequestBody UpdateStatusRequest request,
                                            @AuthenticationPrincipal AuthUser user) {
        return applicationService.updateStatus(id, request.status(), user);
    }
}
