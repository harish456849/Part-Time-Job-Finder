package com.parttimejobs.application.client;

import com.parttimejobs.application.dto.InternalApplicantProfile;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

/**
 * Resolved through Eureka. The shared Feign interceptor adds X-Internal-Token.
 */
@FeignClient(name = "auth-service")
public interface AuthServiceClient {

    @GetMapping("/internal/users/{userId}/profile")
    InternalApplicantProfile profile(@PathVariable("userId") Long userId);

    @GetMapping("/internal/users/{userId}/certificates/{certificateId}/file")
    ResponseEntity<byte[]> certificateFile(@PathVariable("userId") Long userId,
                                           @PathVariable("certificateId") Long certificateId);
}
