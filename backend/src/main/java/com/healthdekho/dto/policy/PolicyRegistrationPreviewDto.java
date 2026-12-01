package com.healthdekho.dto.policy;

import com.healthdekho.dto.auth.CustomerProfileDto;
import com.healthdekho.dto.product.InsuranceProductDto;

import java.math.BigDecimal;
import java.time.LocalDate;

public record PolicyRegistrationPreviewDto(
        CustomerProfileDto customer,
        InsuranceProductDto product,
        LocalDate defaultStartDate,
        LocalDate calculatedMaturityDate,
        int installmentCount,
        BigDecimal totalPremiumPayable,
        boolean eligible,
        boolean alreadyRegistered,
        boolean ageEligible,
        String eligibilityMessage
) {
}
