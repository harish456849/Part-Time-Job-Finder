package com.parttimejobs.job.dto;

import com.parttimejobs.job.model.Job;

import java.time.Instant;

/**
 * Service-to-service contract consumed by application-service through Feign.
 * Only the fields needed to build an application snapshot and authorize the
 * poster are exposed.
 */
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
    public static InternalJobResponse from(Job job) {
        return new InternalJobResponse(
                job.getId(),
                job.getTitle(),
                job.getCompany(),
                job.getPosterId(),
                job.getPosterName(),
                job.getPosterEmail(),
                job.getContactEmail(),
                job.isActive(),
                job.getPostedAt()
        );
    }
}
