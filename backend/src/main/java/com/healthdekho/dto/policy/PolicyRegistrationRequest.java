package com.healthdekho.dto.policy;

import jakarta.validation.constraints.NotBlank;

import java.time.LocalDate;

public record PolicyRegistrationRequest(
        @NotBlank(message = "Product code is required")
        String productCode,

        LocalDate policyStartDate
) {
}
