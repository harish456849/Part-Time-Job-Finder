package com.parttimejobs.application.controller;

import com.parttimejobs.application.service.ApplicationService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/** Consumed by auth-service's admin dashboard through Feign. */
@RestController
@RequestMapping("/internal")
public class InternalStatsController {

    private final ApplicationService applicationService;

    public InternalStatsController(ApplicationService applicationService) {
        this.applicationService = applicationService;
    }

    @GetMapping("/stats")
    public Map<String, Object> stats() {
        return Map.of("applications", applicationService.count());
    }
}
