package com.parttimejobs.auth.controller;

import com.parttimejobs.auth.client.ApplicationServiceClient;
import com.parttimejobs.auth.client.JobServiceClient;
import com.parttimejobs.auth.dto.UserResponse;
import com.parttimejobs.auth.model.AppUser;
import com.parttimejobs.auth.repository.UserRepository;
import com.parttimejobs.common.exception.ResourceNotFoundException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

/**
 * User administration lives in auth-service. The aggregate counters are pulled
 * from the services that own those tables via Feign + Eureka, so no service
 * reads another service's schema.
 */
@RestController
@RequestMapping("/api/admin")
public class AdminController {

    private static final Logger log = LoggerFactory.getLogger(AdminController.class);

    private final UserRepository userRepository;
    private final JobServiceClient jobServiceClient;
    private final ApplicationServiceClient applicationServiceClient;

    public AdminController(UserRepository userRepository,
                           JobServiceClient jobServiceClient,
                           ApplicationServiceClient applicationServiceClient) {
        this.userRepository = userRepository;
        this.jobServiceClient = jobServiceClient;
        this.applicationServiceClient = applicationServiceClient;
    }

    @GetMapping("/users")
    public List<UserResponse> users() {
        return userRepository.findAllByOrderByCreatedAtDesc()
                .stream()
                .map(UserResponse::from)
                .toList();
    }

    @GetMapping("/stats")
    public Map<String, Object> stats() {
        return Map.of(
                "users", userRepository.count(),
                "jobs", count(() -> jobServiceClient.stats(), "jobs"),
                "applications", count(() -> applicationServiceClient.stats(), "applications")
        );
    }

    @PatchMapping("/users/{id}/enabled")
    public UserResponse setEnabled(@PathVariable Long id, @RequestParam boolean enabled) {
        AppUser user = userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        user.setEnabled(enabled);
        return UserResponse.from(userRepository.save(user));
    }

    private long count(Supplier<Map<String, Object>> call, String key) {
        try {
            Object value = call.get().get(key);
            return value instanceof Number number ? number.longValue() : 0L;
        } catch (Exception ex) {
            // The dashboard should still render if a downstream service is
            // temporarily unavailable; the counter shows 0 instead of a 500.
            log.warn("Could not read {} count from downstream service: {}", key, ex.getMessage());
            return 0L;
        }
    }
}
