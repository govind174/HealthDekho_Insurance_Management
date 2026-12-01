package com.healthdekho.dto.product;

import com.healthdekho.entity.PremiumFrequency;

import java.math.BigDecimal;

public record InsuranceProductDto(
        Long productId,
        String productCode,
        String policyName,
        String policyType,
        Integer policyTermYears,
        BigDecimal sumInsured,
        PremiumFrequency premiumFrequency,
        BigDecimal premiumAmount,
        Integer minEntryAge,
        Integer maxEntryAge,
        String description,
        Boolean active,
        boolean ageEligible
) {
}
