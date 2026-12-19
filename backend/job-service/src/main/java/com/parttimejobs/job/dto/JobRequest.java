package com.parttimejobs.job.dto;

import com.parttimejobs.job.model.PayType;
import com.parttimejobs.job.model.Shift;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;

public record JobRequest(
        @NotBlank(message = "Title is required")
        String title,

        @NotBlank(message = "Company is required")
        String company,

        @NotBlank(message = "Category is required")
        String category,

        @NotBlank(message = "Description is required")
        @Size(max = 2000, message = "Description must be under 2000 characters")
        String description,

        @NotBlank(message = "City is required")
        String city,

        String location,

        @NotNull(message = "Pay amount is required")
        @DecimalMin(value = "0.0", inclusive = false, message = "Pay amount must be greater than 0")
        BigDecimal payAmount,

        @NotNull(message = "Pay type is required")
        PayType payType,

        @Min(value = 1, message = "Hours per week must be at least 1")
        @Max(value = 168, message = "Hours per week cannot exceed 168")
        Integer hoursPerWeek,

        Shift shift,

        @Email(message = "Enter a valid contact email")
        String contactEmail,

        String contactPhone
) {
}
