package com.parttimejobs.application.dto;

import jakarta.validation.constraints.Size;

/**
 * The applicant's identity comes from the JWT, never from the request body.
 */
public record ApplicationRequest(
        String phone,

        @Size(max = 2000, message = "Message must be under 2000 characters")
        String message
) {
}
