package com.parttimejobs.auth.controller;

import com.parttimejobs.auth.dto.InternalApplicantProfile;
import com.parttimejobs.auth.service.ProfileService;
import org.springframework.core.io.Resource;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Not exposed by the gateway. Reachable only with the shared internal token,
 * and consumed by application-service to snapshot an applicant's profile and
 * stream their certificates to the recruiter who received the application.
 */
@RestController
@RequestMapping("/internal/users/{userId}")
public class InternalProfileController {

    private final ProfileService profileService;

    public InternalProfileController(ProfileService profileService) {
        this.profileService = profileService;
    }

    @GetMapping("/profile")
    public InternalApplicantProfile profile(@PathVariable Long userId) {
        return profileService.internalProfile(userId);
    }

    @GetMapping("/certificates/{certificateId}/file")
    public ResponseEntity<Resource> certificateFile(@PathVariable Long userId,
                                                    @PathVariable Long certificateId) {
        return profileService.internalCertificateFile(userId, certificateId).toResponseEntity();
    }
}
