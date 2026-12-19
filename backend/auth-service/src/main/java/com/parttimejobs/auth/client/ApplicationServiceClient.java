package com.parttimejobs.auth.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;

import java.util.Map;

@FeignClient(name = "application-service", path = "/internal")
public interface ApplicationServiceClient {

    @GetMapping("/stats")
    Map<String, Object> stats();
}
