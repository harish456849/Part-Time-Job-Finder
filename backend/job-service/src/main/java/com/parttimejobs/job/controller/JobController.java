package com.parttimejobs.job.controller;

import com.parttimejobs.common.security.AuthUser;
import com.parttimejobs.job.dto.JobRequest;
import com.parttimejobs.job.dto.JobResponse;
import com.parttimejobs.job.service.JobService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/jobs")
public class JobController {

    private final JobService jobService;

    public JobController(JobService jobService) {
        this.jobService = jobService;
    }

    @GetMapping
    public List<JobResponse> list(@RequestParam(required = false) String q,
                                  @RequestParam(required = false) String category,
                                  @RequestParam(required = false) String city) {
        return jobService.search(q, category, city);
    }

    @GetMapping("/mine")
    public List<JobResponse> mine(@AuthenticationPrincipal AuthUser user) {
        return jobService.myJobs(user);
    }

    @GetMapping("/{id}")
    public JobResponse get(@PathVariable Long id) {
        return jobService.get(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public JobResponse create(@Valid @RequestBody JobRequest request,
                              @AuthenticationPrincipal AuthUser user) {
        return jobService.create(request, user);
    }
}
