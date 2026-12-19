package com.parttimejobs.application.dto;

import java.time.Instant;

/** Mirror of job-service's InternalJobResponse, used by the Feign client. */
public record InternalJobResponse(
        Long id,
        String title,
        String company,
        Long posterId,
        String posterName,
        String posterEmail,
        String contactEmail,
        boolean active,
        Instant postedAt
) {
}
