package com.healthdekho.dto.policy;

import com.healthdekho.entity.PolicyStatus;
import com.healthdekho.entity.PremiumFrequency;

import java.math.BigDecimal;
import java.time.LocalDate;

public record CustomerPolicyDto(
        Long policyId,
        String policyNumber,
        Long productId,
        String productCode,
        String policyName,
        String policyType,
        Integer policyTermYears,
        LocalDate policyStartDate,
        LocalDate policyMaturityDate,
        PremiumFrequency premiumFrequency,
        BigDecimal premiumAmount,
        BigDecimal sumInsured,
        BigDecimal totalPremiumPayable,
        BigDecimal totalPremiumPaid,
        BigDecimal remainingPremium,
        String premiumPaymentStatus,
        PolicyStatus policyStatus
) {
}
