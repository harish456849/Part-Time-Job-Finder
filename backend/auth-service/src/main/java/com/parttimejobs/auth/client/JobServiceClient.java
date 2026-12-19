package com.parttimejobs.auth.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;

import java.util.Map;

@FeignClient(name = "job-service", path = "/internal")
public interface JobServiceClient {

    @GetMapping("/stats")
    Map<String, Object> stats();
}
