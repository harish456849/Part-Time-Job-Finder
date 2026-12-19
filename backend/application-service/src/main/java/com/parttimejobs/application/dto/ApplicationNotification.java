package com.parttimejobs.application.dto;

import java.time.Instant;

/**
 * Everything the notification email needs, captured inside the transaction so
 * the async mail task never touches lazy data.
 */
public record ApplicationNotification(
        Long jobId,
        String jobTitle,
        String company,
        String posterName,
        String posterEmail,
        String applicantName,
        String applicantEmail,
        String applicantPhone,
        String message,
        Instant appliedAt
) {
}
