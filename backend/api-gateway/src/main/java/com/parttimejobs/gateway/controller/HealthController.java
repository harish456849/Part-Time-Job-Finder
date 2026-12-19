package com.parttimejobs.gateway.controller;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.Map;

/**
 * Public readiness probe used by start-dev.bat, check-backend.bat and the
 * frontend. Served by the gateway itself so it works even before the
 * downstream services have registered with Eureka.
 */
@RestController
public class HealthController {

    @GetMapping("/api/health")
    public Map<String, Object> health() {
        return Map.of(
                "status", "ok",
                "service", "api-gateway",
                "timestamp", Instant.now().toString()
        );
    }
}
