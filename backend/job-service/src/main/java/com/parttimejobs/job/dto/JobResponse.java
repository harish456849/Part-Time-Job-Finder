package com.parttimejobs.job.dto;

import com.parttimejobs.job.model.Job;
import com.parttimejobs.job.model.PayType;
import com.parttimejobs.job.model.Shift;

import java.math.BigDecimal;
import java.time.Instant;

public record JobResponse(
        Long id,
        String title,
        String company,
        String category,
        String description,
        String city,
        String location,
        BigDecimal payAmount,
        PayType payType,
        Integer hoursPerWeek,
        Shift shift,
        String contactEmail,
        String contactPhone,
        boolean active,
        Instant postedAt,
        Long posterId,
        String posterName,
        String posterEmail
) {
    public static JobResponse from(Job job) {
        return new JobResponse(
                job.getId(),
                job.getTitle(),
                job.getCompany(),
                job.getCategory(),
                job.getDescription(),
                job.getCity(),
                job.getLocation(),
                job.getPayAmount(),
                job.getPayType(),
                job.getHoursPerWeek(),
                job.getShift(),
                job.getContactEmail(),
                job.getContactPhone(),
                job.isActive(),
                job.getPostedAt(),
                job.getPosterId(),
                job.getPosterName(),
                job.getPosterEmail()
        );
    }
}
