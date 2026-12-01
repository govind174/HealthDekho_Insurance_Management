package com.healthdekho.dto.recommendation;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

public record RecommendationRequest(
        @PastOrPresent(message = "Date of birth cannot be in the future")
        LocalDate dateOfBirth,

        @NotBlank(message = "Insurance goals and preferences are required")
        @Size(max = 500, message = "Insurance goal must not exceed 500 characters")
        String insuranceGoal,

        @Positive(message = "Preferred policy term must be positive")
        Integer preferredTermYears,

        @Size(max = 50, message = "Preferred policy type must not exceed 50 characters")
        String preferredPolicyType,

        @Size(max = 500, message = "Additional preferences must not exceed 500 characters")
        String additionalPreferences
) {
}
