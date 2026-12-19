package com.parttimejobs.auth.controller;

import com.parttimejobs.auth.dto.CertificateResponse;
import com.parttimejobs.auth.dto.ProfileRequest;
import com.parttimejobs.auth.dto.ProfileResponse;
import com.parttimejobs.auth.service.ProfileService;
import com.parttimejobs.common.security.AuthUser;
import jakarta.validation.Valid;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/profile")
public class ProfileController {

    private final ProfileService profileService;

    public ProfileController(ProfileService profileService) {
        this.profileService = profileService;
    }

    @GetMapping
    public ProfileResponse get(@AuthenticationPrincipal AuthUser user) {
        return profileService.getProfile(user);
    }

    @PutMapping
    public ProfileResponse update(@Valid @RequestBody ProfileRequest request,
                                  @AuthenticationPrincipal AuthUser user) {
        return profileService.updateProfile(user, request);
    }

    @PostMapping(value = "/certificates", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public CertificateResponse upload(@RequestParam(value = "file", required = false) MultipartFile file,
                                      @RequestParam(value = "title", required = false) String title,
                                      @RequestParam(value = "issuer", required = false) String issuer,
                                      @RequestParam(value = "issuedOn", required = false) String issuedOn,
                                      @AuthenticationPrincipal AuthUser user) {
        return profileService.addCertificate(user, file, title, issuer, issuedOn);
    }

    @DeleteMapping("/certificates/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id, @AuthenticationPrincipal AuthUser user) {
        profileService.deleteCertificate(user, id);
    }

    @GetMapping("/certificates/{id}/file")
    public ResponseEntity<Resource> download(@PathVariable Long id,
                                             @AuthenticationPrincipal AuthUser user) {
        return profileService.certificateFile(user, id).toResponseEntity();
    }
}
