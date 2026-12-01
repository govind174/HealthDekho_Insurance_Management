package com.healthdekho.dto.recommendation;

import com.healthdekho.entity.PremiumFrequency;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record RecommendationItemDto(
        Long recommendationId,
        String productCode,
        String policyName,
        String policyType,
        Integer policyTermYears,
        BigDecimal sumInsured,
        PremiumFrequency premiumFrequency,
        BigDecimal premiumAmount,
        String recommendationReason,
        String suitabilityDescription,
        String aiModel,
        Integer rankOrder,
        LocalDateTime createdAt
) {
}
