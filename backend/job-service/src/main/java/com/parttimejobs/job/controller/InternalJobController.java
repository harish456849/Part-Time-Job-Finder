package com.parttimejobs.job.controller;

import com.parttimejobs.job.dto.InternalJobResponse;
import com.parttimejobs.job.repository.JobRepository;
import com.parttimejobs.job.service.JobService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * Not exposed by the gateway. Reachable only with the shared internal token,
 * and consumed by application-service and auth-service.
 */
@RestController
@RequestMapping("/internal")
public class InternalJobController {

    private final JobService jobService;
    private final JobRepository jobRepository;

    public InternalJobController(JobService jobService, JobRepository jobRepository) {
        this.jobService = jobService;
        this.jobRepository = jobRepository;
    }

    @GetMapping("/jobs/{id}")
    public InternalJobResponse job(@PathVariable Long id) {
        return jobService.internalGet(id);
    }

    @GetMapping("/stats")
    public Map<String, Object> stats() {
        return Map.of("jobs", jobRepository.count());
    }
}
