package com.parttimejobs.auth.dto;

import jakarta.validation.constraints.Size;

/**
 * Everything is optional: a student may fill in only what is useful for the
 * job they are applying to.
 */
public record ProfileRequest(
        @Size(max = 30, message = "Phone must be under 30 characters")
        String phone,

        @Size(max = 80, message = "City must be under 80 characters")
        String city,

        @Size(max = 200, message = "Education must be under 200 characters")
        String education,

        @Size(max = 1000, message = "Skills must be under 1000 characters")
        String skills,

        @Size(max = 1000, message = "Experience must be under 1000 characters")
        String experience,

        @Size(max = 120, message = "Availability must be under 120 characters")
        String availability,

        @Size(max = 1500, message = "About must be under 1500 characters")
        String about
) {
}
