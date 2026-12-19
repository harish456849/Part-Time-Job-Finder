package com.parttimejobs.application.client;

import com.parttimejobs.application.dto.InternalJobResponse;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

/**
 * Resolved through Eureka (lb) by Spring Cloud LoadBalancer. The shared Feign
 * interceptor adds the X-Internal-Token header.
 */
@FeignClient(name = "job-service")
public interface JobServiceClient {

    @GetMapping("/internal/jobs/{id}")
    InternalJobResponse job(@PathVariable("id") Long id);
}
